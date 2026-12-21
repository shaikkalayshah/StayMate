-- Optional read-only checks for MySQL Workbench. Run with your Workbench administrator.
USE staymate_db;

-- A stock installation has 33 base tables and all 4 additions.
SELECT COUNT(*) AS installed_tables,
       SUM(table_name IN ('billing_events','service_files','resident_preferences','operation_keys')) AS added_tables
FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE';

-- Each count should be zero. Review unexpected rows before changing any data.
SELECT 'Inconsistent paid amount' AS issue, COUNT(*) AS problems
FROM invoices i LEFT JOIN (
    SELECT invoice_id, SUM(amount) AS paid FROM payments WHERE verification_status='VERIFIED' GROUP BY invoice_id
) v USING(invoice_id)
WHERE i.paid_amount<>COALESCE(v.paid,0)
UNION ALL
SELECT 'Missing verified receipt',COUNT(*) FROM payments
WHERE verification_status='VERIFIED' AND (receipt_number IS NULL OR receipt_number='')
UNION ALL
SELECT 'Overlapping approved leave',COUNT(*) FROM leave_requests l JOIN leave_requests r
  ON l.resident_id=r.resident_id AND l.leave_id<r.leave_id AND l.start_date<=r.end_date AND r.start_date<=l.end_date
WHERE l.leave_status='APPROVED' AND r.leave_status='APPROVED'
UNION ALL
SELECT 'Inconsistent visitor times',COUNT(*) FROM visitors
WHERE visitor_status='CHECKED_OUT' AND (check_in_at IS NULL OR check_out_at IS NULL OR check_out_at<check_in_at)
UNION ALL
SELECT 'Invalid settlement balance',COUNT(*) FROM checkout_settlements
WHERE refund_due<0 OR held<>deduction+refunded+refund_due;

-- Change 4 below if checking another property. This shows current rent balances and
-- completed settlements in separate grids so a deposit is never added to rent.
SELECT invoice_number,resident_id,billing_month,total_amount,paid_amount,
       IF(invoice_status='CANCELLED',0,outstanding_amount) AS balance,invoice_status
FROM invoices WHERE property_id=4 ORDER BY billing_month DESC, invoice_id DESC LIMIT 30;

SELECT a.resident_id, a.actual_checkout_date, s.held AS deposit_at_checkout, s.deduction,
       s.refunded, s.refund_due, s.rent_due AS rent_at_checkout, s.rent_credit
FROM checkout_settlements s JOIN checkout_requests q USING(checkout_request_id)
JOIN allocations a USING(allocation_id)
WHERE a.property_id=4 ORDER BY s.checkout_request_id DESC LIMIT 30;
