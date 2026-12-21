-- Run once as a local administrator. Keep the generated password private.
-- If the account exists, stop and use its existing credentials.
CREATE USER 'staymate_check'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT (bed_id) ON staymate_db.beds TO 'staymate_check'@'localhost';
