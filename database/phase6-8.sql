-- StayMate 6–8 | Apply after the 29-table Phase 5 upgrade, as the Workbench administrator.
-- Additive. No reseeding, password changes or database resets.
USE staymate_db;

CREATE TABLE IF NOT EXISTS service_files (
    file_key CHAR(36) PRIMARY KEY,
    jpeg MEDIUMBLOB NOT NULL
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS resident_preferences (
    user_id BIGINT PRIMARY KEY,
    meal_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    bulletin_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS operation_keys (
    user_id BIGINT NOT NULL,
    submission CHAR(36) NOT NULL,
    operation VARCHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(user_id, submission, operation),
    FOREIGN KEY(user_id) REFERENCES users(user_id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS billing_events (
    event_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    actor BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    explanation VARCHAR(500) NOT NULL,
    before_amount DECIMAL(12,2) NOT NULL,
    after_amount DECIMAL(12,2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(invoice_id) REFERENCES invoices(invoice_id),
    FOREIGN KEY(actor) REFERENCES users(user_id)
) ENGINE=InnoDB;
GRANT SELECT,INSERT ON staymate_db.service_files TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.resident_preferences TO 'staymate_check'@'localhost';
GRANT INSERT ON staymate_db.operation_keys TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT ON staymate_db.billing_events TO 'staymate_check'@'localhost';
GRANT UPDATE(full_name,phone) ON staymate_db.users TO 'staymate_check'@'localhost';
GRANT UPDATE(electricity_charge,water_charge,food_charge,other_charges,discount,late_fee,paid_amount) ON staymate_db.invoices TO 'staymate_check'@'localhost';
GRANT UPDATE(refunded) ON staymate_db.checkout_settlements TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE(verification_status,verified_by,verified_at,rejection_reason,receipt_number) ON staymate_db.payments TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.expenses TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.complaints TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT ON staymate_db.complaint_updates TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.food_menus TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT ON staymate_db.food_feedback TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.leave_requests TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.visitors TO 'staymate_check'@'localhost';
GRANT SELECT,INSERT,UPDATE ON staymate_db.announcements TO 'staymate_check'@'localhost';
SELECT COUNT(*) installed_tables FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE';
