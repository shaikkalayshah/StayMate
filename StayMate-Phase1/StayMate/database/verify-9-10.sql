-- Optional, read-only release checks. Run with your existing Workbench connection.
USE staymate_db;
SELECT COUNT(*) AS installed_tables
FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE';

-- Each issue count should be zero. If any are nonzero, investigate before changing data.
SELECT 'Room capacity mismatch' issue, COUNT(*) issue_count FROM (
 SELECT r.room_id FROM rooms r LEFT JOIN beds b ON r.room_id=b.room_id
 GROUP BY r.room_id,r.capacity HAVING COUNT(b.bed_id)<>r.capacity
) mismatch
UNION ALL SELECT 'Bed and allocation disagree', COUNT(*)
FROM beds b LEFT JOIN allocations a ON a.active_bed=b.bed_id
WHERE (b.bed_status='OCCUPIED')<>(a.allocation_id IS NOT NULL)
UNION ALL SELECT 'Reservation and bed disagree', COUNT(*)
FROM beds b LEFT JOIN accommodation_requests ar ON ar.reserved_bed_id=b.bed_id AND ar.request_status='APPROVED'
WHERE (b.bed_status='RESERVED')<>(ar.request_id IS NOT NULL)
UNION ALL SELECT 'Paid amount differs from verified records',COUNT(*)
FROM invoices i LEFT JOIN (SELECT invoice_id,SUM(amount) paid FROM payments
WHERE verification_status='VERIFIED' GROUP BY invoice_id) t USING(invoice_id)
WHERE i.paid_amount<>COALESCE(t.paid,0)
UNION ALL SELECT 'Invalid verified receipt',COUNT(*) FROM payments
WHERE verification_status='VERIFIED' AND (receipt_number IS NULL OR receipt_number='' OR verified_at IS NULL)
UNION ALL SELECT 'Invalid transfer chain',COUNT(*) FROM allocations a
LEFT JOIN allocations prev ON a.previous_allocation_id=prev.allocation_id
WHERE a.previous_allocation_id IS NOT NULL AND
(prev.allocation_id IS NULL OR prev.property_id<>a.property_id OR prev.resident_id<>a.resident_id OR prev.allocation_status<>'TRANSFERRED')
UNION ALL SELECT 'Inconsistent checkout deposit',COUNT(*) FROM checkout_settlements
WHERE refund_due<0 OR held<>deduction+refunded+refund_due
UNION ALL SELECT 'Visitor missing entry or exit',COUNT(*) FROM visitors
WHERE visitor_status='CHECKED_OUT' AND (check_in_at IS NULL OR check_out_at IS NULL OR check_out_at<check_in_at)
UNION ALL SELECT 'Overlapping approved leave',COUNT(*) FROM leave_requests l JOIN leave_requests r
ON l.resident_id=r.resident_id AND l.leave_id<r.leave_id AND l.start_date<=r.end_date AND r.start_date<=l.end_date
WHERE l.leave_status='APPROVED' AND r.leave_status='APPROVED';

-- Compare with the unfiltered owner dashboard for the current month in India.
WITH bounds AS (
 SELECT DATE_FORMAT(UTC_TIMESTAMP()+INTERVAL 330 MINUTE,'%Y-%m-01') start_day,
 DATE(UTC_TIMESTAMP()+INTERVAL 330 MINUTE) end_day
), collected AS (
 SELECT i.property_id,SUM(t.amount) income FROM payments t JOIN invoices i USING(invoice_id)
 CROSS JOIN bounds WHERE t.verification_status='VERIFIED' AND t.payment_date BETWEEN start_day AND end_day GROUP BY i.property_id
), spent AS (
 SELECT property_id,SUM(amount) expenses FROM expenses CROSS JOIN bounds
 WHERE expense_date BETWEEN start_day AND end_day GROUP BY property_id
), balances AS (
 SELECT property_id,SUM(outstanding_amount) due FROM invoices WHERE invoice_status<>'CANCELLED' GROUP BY property_id
)
SELECT p.property_id,p.property_name,COALESCE(c.income,0.00) verified_income,
 COALESCE(s.expenses,0.00) expenses,COALESCE(c.income,0.00)-COALESCE(s.expenses,0.00) net,
 COALESCE(b.due,0.00) all_months_due
FROM properties p LEFT JOIN collected c USING(property_id) LEFT JOIN spent s USING(property_id)
LEFT JOIN balances b USING(property_id) WHERE p.property_status='ACTIVE' ORDER BY p.property_id;
