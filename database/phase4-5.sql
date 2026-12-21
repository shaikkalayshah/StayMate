-- Apply after Phase 3 as local database administrator. No password changes or reseeding.
USE staymate_db;
CREATE TABLE IF NOT EXISTS resident_photo_data (
  user_id BIGINT PRIMARY KEY,
  jpeg MEDIUMBLOB NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;
GRANT SELECT,INSERT,UPDATE,DELETE ON staymate_db.resident_photo_data TO 'staymate_check'@'localhost';
CREATE TABLE IF NOT EXISTS property_photo_data (
  image_id BIGINT PRIMARY KEY,
  jpeg MEDIUMBLOB NOT NULL,
  FOREIGN KEY (image_id) REFERENCES property_images(image_id) ON DELETE CASCADE
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS checkout_settlements (
  checkout_request_id BIGINT PRIMARY KEY,
  held DECIMAL(12,2) NOT NULL,
  deduction DECIMAL(12,2) NOT NULL,
  refunded DECIMAL(12,2) NOT NULL,
  refund_due DECIMAL(12,2) GENERATED ALWAYS AS (held-deduction-refunded) STORED,
  rent_due DECIMAL(12,2) NOT NULL,
  rent_credit DECIMAL(12,2) NOT NULL DEFAULT 0,
  notes VARCHAR(500) NOT NULL,
  CHECK (LEAST(held,deduction,refunded,refund_due,rent_due,rent_credit)>=0),
  FOREIGN KEY (checkout_request_id) REFERENCES checkout_requests(checkout_request_id)
) ENGINE=InnoDB;
GRANT SELECT,INSERT,UPDATE ON staymate_db.properties TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.property_settings TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.property_managers TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.rooms TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.beds TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.resident_profiles TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.accommodation_requests TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.allocations TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.checkout_requests TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,DELETE ON staymate_db.property_amenities TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,DELETE,UPDATE(is_primary) ON staymate_db.property_images TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT ON staymate_db.property_photo_data TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT ON staymate_db.checkout_settlements TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT ON staymate_db.deposit_transactions TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE(base_rent,invoice_status) ON staymate_db.invoices TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE(is_read,read_at) ON staymate_db.notifications TO 'staymate_check'@'localhost';
GRANT INSERT ON staymate_db.audit_logs TO 'staymate_check'@'localhost';
SELECT COUNT(*) AS installed_tables FROM information_schema.tables WHERE table_schema='staymate_db' AND table_type='BASE TABLE';
