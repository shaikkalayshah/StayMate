-- Optional read-only checks. Run using your Workbench administrator connection.
USE staymate_db;
SELECT COUNT(*) AS installed_tables FROM information_schema.tables
WHERE table_schema='staymate_db' AND table_type='BASE TABLE';
SELECT p.property_id,p.property_name,p.publication_status,COUNT(b.bed_id) AS beds,
 SUM(IF(b.bed_status='AVAILABLE',1,0)) AS available,
 SUM(IF(b.bed_status='OCCUPIED',1,0)) AS occupied,
 SUM(IF(b.bed_status='RESERVED',1,0)) AS reserved_count
FROM properties p LEFT JOIN rooms r ON r.property_id=p.property_id AND r.room_status<>'ARCHIVED'
LEFT JOIN beds b ON b.room_id=r.room_id
WHERE p.property_status='ACTIVE' GROUP BY p.property_id;
-- Each of the next three checks should return no rows.
SELECT r.room_id, r.capacity, COUNT(b.bed_id) AS actual_beds
FROM rooms r LEFT JOIN beds b USING(room_id) GROUP BY r.room_id HAVING actual_beds<>r.capacity;
SELECT b.bed_id,b.bed_status FROM beds b LEFT JOIN allocations a ON a.active_bed=b.bed_id
WHERE (b.bed_status='OCCUPIED')<>(a.allocation_id IS NOT NULL);
SELECT b.bed_id,b.bed_status FROM beds b LEFT JOIN accommodation_requests q
 ON q.reserved_bed_id=b.bed_id AND q.request_status='APPROVED'
WHERE (b.bed_status='RESERVED')<>(q.request_id IS NOT NULL);
