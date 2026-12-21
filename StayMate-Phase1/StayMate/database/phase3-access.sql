-- Run as the local administrator after Phase 2. No rows or passwords are changed.
GRANT SELECT (user_id,full_name,email,phone,password_hash,role,account_status),
  INSERT (full_name,email,phone,password_hash,role), UPDATE (password_hash)
  ON staymate_db.users TO 'staymate_check'@'localhost';
GRANT SELECT, INSERT, UPDATE (used_at) ON staymate_db.password_reset_tokens TO 'staymate_check'@'localhost';
GRANT SELECT (property_id,property_name,owner_id,city,property_status) ON staymate_db.properties TO 'staymate_check'@'localhost';
GRANT SELECT (manager_id,property_id,active) ON staymate_db.property_managers TO 'staymate_check'@'localhost';
GRANT SELECT (resident_id,property_id,allocation_status) ON staymate_db.allocations TO 'staymate_check'@'localhost';
SHOW GRANTS FOR 'staymate_check'@'localhost';
