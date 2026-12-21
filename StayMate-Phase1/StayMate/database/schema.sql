-- StayMate | Phase 2.2 | MySQL 8.0.46
-- Run once in an empty staymate_db. DDL commits implicitly. Stop at the first error.
-- No database deletion, credentials or seed records. Use UTC for JDBC sessions.
USE staymate_db;
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;
SET SESSION time_zone = '+00:00';

-- 01. Accounts and access
CREATE TABLE users (
  user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(254) NOT NULL UNIQUE,
  phone VARCHAR(20) NOT NULL,
  password_hash VARCHAR(512) NOT NULL,
  role ENUM('OWNER','MANAGER','RESIDENT') NOT NULL,
  account_status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  profile_image_path VARCHAR(512),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CHECK (CHAR_LENGTH(TRIM(full_name)) > 0),
  CHECK (CHAR_LENGTH(TRIM(email)) > 0)
) ENGINE=InnoDB;

CREATE TABLE properties (
  property_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  property_name VARCHAR(150) NOT NULL,
  description TEXT,
  property_type ENUM('PG','HOSTEL','CO_LIVING','SHARED_ACCOMMODATION') NOT NULL,
  accommodation_category ENUM('MEN','WOMEN','MIXED') NOT NULL,
  address_line VARCHAR(255) NOT NULL,
  locality VARCHAR(120) NOT NULL,
  city VARCHAR(100) NOT NULL,
  state VARCHAR(100) NOT NULL,
  pin_code CHAR(6) NOT NULL,
  contact_phone VARCHAR(20),
  contact_email VARCHAR(254),
  total_floors SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  food_available BOOLEAN NOT NULL DEFAULT FALSE,
  check_in_time TIME,
  check_out_time TIME,
  house_rules TEXT,
  check_in_requirements TEXT,
  publication_status ENUM('DRAFT','PUBLISHED','UNPUBLISHED') NOT NULL DEFAULT 'DRAFT',
  property_status ENUM('ACTIVE','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (owner_id) REFERENCES users(user_id),
  INDEX ix_location (city,locality),
  INDEX ix_public (publication_status,property_status,created_at),
  CHECK (total_floors > 0),
  CHECK (property_status = 'ACTIVE' OR publication_status <> 'PUBLISHED')
) ENGINE=InnoDB;

CREATE TABLE property_managers (
  assignment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL,
  manager_id BIGINT NOT NULL,
  assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  UNIQUE (property_id,manager_id),
  INDEX ix_manager (manager_id,active),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  FOREIGN KEY (manager_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE property_amenities (
  amenity_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL,
  amenity_name VARCHAR(100) NOT NULL,
  UNIQUE (property_id,amenity_name),
  FOREIGN KEY (property_id) REFERENCES properties(property_id)
) ENGINE=InnoDB;

CREATE TABLE property_images (
  image_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL,
  image_path VARCHAR(512) NOT NULL,
  is_primary BOOLEAN NOT NULL DEFAULT FALSE,
  uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  primary_for BIGINT GENERATED ALWAYS AS (IF(is_primary,property_id,NULL)) STORED UNIQUE,
  FOREIGN KEY (property_id) REFERENCES properties(property_id)
) ENGINE=InnoDB;

-- 06. Inventory. Property IDs in composite keys prevent cross-property bookings.
CREATE TABLE rooms (
  room_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL,
  room_number VARCHAR(20) NOT NULL,
  floor_number SMALLINT NOT NULL,
  capacity TINYINT UNSIGNED NOT NULL,
  sharing_type TINYINT GENERATED ALWAYS AS (capacity) STORED,
  monthly_rent DECIMAL(12,2) NOT NULL,
  security_deposit DECIMAL(12,2) NOT NULL DEFAULT 0,
  ac_available BOOLEAN NOT NULL DEFAULT FALSE,
  attached_bathroom BOOLEAN NOT NULL DEFAULT FALSE,
  description TEXT,
  room_status ENUM('ACTIVE','MAINTENANCE','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (property_id,room_number),
  UNIQUE (room_id,property_id),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  CHECK (capacity BETWEEN 1 AND 6),
  CHECK (monthly_rent >= 0 AND security_deposit >= 0)
) ENGINE=InnoDB;

CREATE TABLE beds (
  bed_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  property_id BIGINT NOT NULL,
  bed_number VARCHAR(32) NOT NULL,
  bed_status ENUM('AVAILABLE','RESERVED','OCCUPIED','MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE (room_id,bed_number),
  UNIQUE (bed_id,property_id),
  INDEX ix_bed_status (bed_status,property_id),
  FOREIGN KEY (room_id,property_id) REFERENCES rooms(room_id,property_id)
) ENGINE=InnoDB;

CREATE TABLE resident_profiles (
  resident_profile_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  date_of_birth DATE,
  occupation ENUM('STUDENT','EMPLOYEE','JOB_SEEKER','INTERN','OTHER'),
  organization_name VARCHAR(180),
  permanent_address TEXT,
  emergency_contact_name VARCHAR(120),
  emergency_contact_phone VARCHAR(20),
  verification_status ENUM('PENDING','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE accommodation_requests (
  request_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  resident_id BIGINT NOT NULL,
  property_id BIGINT NOT NULL,
  preferred_sharing_type TINYINT,
  expected_check_in_date DATE NOT NULL,
  expected_duration VARCHAR(80) NOT NULL,
  minimum_rent DECIMAL(12,2),
  maximum_rent DECIMAL(12,2),
  message VARCHAR(1000),
  request_status ENUM('PENDING','APPROVED','REJECTED','CANCELLED','EXPIRED','COMPLETED') NOT NULL DEFAULT 'PENDING',
  reserved_bed_id BIGINT,
  reservation_expires_at TIMESTAMP NULL,
  decision_reason VARCHAR(500),
  reviewed_by BIGINT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  pending_for BIGINT GENERATED ALWAYS AS (IF(request_status='PENDING',resident_id,NULL)) STORED,
  live_reservation BIGINT GENERATED ALWAYS AS (IF(request_status='APPROVED',reserved_bed_id,NULL)) STORED UNIQUE,
  UNIQUE (pending_for,property_id),
  INDEX ix_expiry (request_status,reservation_expires_at),
  INDEX ix_requests (property_id,request_status,created_at),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  FOREIGN KEY (reserved_bed_id,property_id) REFERENCES beds(bed_id,property_id),
  FOREIGN KEY (reviewed_by) REFERENCES users(user_id),
  CHECK (preferred_sharing_type BETWEEN 1 AND 6),
  CHECK (minimum_rent >= 0 AND maximum_rent >= 0 AND minimum_rent <= maximum_rent),
  CHECK (request_status <> 'APPROVED' OR (reserved_bed_id IS NOT NULL AND reservation_expires_at IS NOT NULL))
) ENGINE=InnoDB;

-- NULL generated keys allow any number of closed historical allocations.
CREATE TABLE allocations (
  allocation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  resident_id BIGINT NOT NULL,
  property_id BIGINT NOT NULL,
  bed_id BIGINT NOT NULL,
  agreed_monthly_rent DECIMAL(12,2) NOT NULL,
  agreed_security_deposit DECIMAL(12,2) NOT NULL,
  joining_date DATE NOT NULL,
  expected_checkout_date DATE,
  actual_checkout_date DATE,
  notice_period_days SMALLINT UNSIGNED NOT NULL DEFAULT 30,
  allocation_status ENUM('ACTIVE','NOTICE_PERIOD','TRANSFERRED','CHECKED_OUT') NOT NULL DEFAULT 'ACTIVE',
  previous_allocation_id BIGINT,
  created_by BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  active_resident BIGINT GENERATED ALWAYS AS (IF(allocation_status IN ('ACTIVE','NOTICE_PERIOD'),resident_id,NULL)) STORED UNIQUE,
  active_bed BIGINT GENERATED ALWAYS AS (IF(allocation_status IN ('ACTIVE','NOTICE_PERIOD'),bed_id,NULL)) STORED UNIQUE,
  UNIQUE (allocation_id,resident_id,property_id),
  INDEX ix_allocations (property_id,allocation_status,expected_checkout_date),
  INDEX ix_resident_status (resident_id,allocation_status),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  FOREIGN KEY (bed_id,property_id) REFERENCES beds(bed_id,property_id),
  FOREIGN KEY (previous_allocation_id) REFERENCES allocations(allocation_id),
  FOREIGN KEY (created_by) REFERENCES users(user_id),
  CHECK (agreed_monthly_rent >= 0 AND agreed_security_deposit >= 0),
  CHECK (expected_checkout_date >= joining_date),
  CHECK (actual_checkout_date >= joining_date),
  CHECK ((allocation_status IN ('ACTIVE','NOTICE_PERIOD')) = (actual_checkout_date IS NULL))
) ENGINE=InnoDB;

-- 11. Financial records. Use the first day of each billing month.
CREATE TABLE invoices (
  invoice_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  invoice_number VARCHAR(64) NOT NULL UNIQUE,
  resident_id BIGINT NOT NULL,
  property_id BIGINT NOT NULL,
  allocation_id BIGINT NOT NULL,
  billing_month DATE NOT NULL,
  base_rent DECIMAL(12,2) NOT NULL,
  electricity_charge DECIMAL(12,2) NOT NULL DEFAULT 0,
  water_charge DECIMAL(12,2) NOT NULL DEFAULT 0,
  food_charge DECIMAL(12,2) NOT NULL DEFAULT 0,
  other_charges DECIMAL(12,2) NOT NULL DEFAULT 0,
  discount DECIMAL(12,2) NOT NULL DEFAULT 0,
  late_fee DECIMAL(12,2) NOT NULL DEFAULT 0,
  total_amount DECIMAL(12,2) GENERATED ALWAYS AS
    (base_rent+electricity_charge+water_charge+food_charge+other_charges+late_fee-discount) STORED,
  paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  outstanding_amount DECIMAL(12,2) GENERATED ALWAYS AS (total_amount-paid_amount) STORED,
  due_date DATE NOT NULL,
  invoice_status ENUM('UNPAID','PARTIALLY_PAID','PAID','OVERDUE','CANCELLED') NOT NULL DEFAULT 'UNPAID',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE (resident_id,property_id,billing_month),
  UNIQUE (invoice_id,resident_id),
  INDEX ix_billing (billing_month,invoice_status),
  INDEX ix_due (property_id,invoice_status,due_date),
  FOREIGN KEY (allocation_id,resident_id,property_id) REFERENCES allocations(allocation_id,resident_id,property_id),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  CHECK (DAYOFMONTH(billing_month)=1),
  CHECK (LEAST(base_rent,electricity_charge,water_charge,food_charge,other_charges,discount,late_fee,paid_amount)>=0),
  CHECK (paid_amount <= total_amount),
  CHECK (invoice_status <> 'PAID' OR outstanding_amount=0),
  CHECK (invoice_status <> 'PARTIALLY_PAID' OR (paid_amount>0 AND outstanding_amount>0))
) ENGINE=InnoDB;

CREATE TABLE payments (
  payment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  invoice_id BIGINT NOT NULL,
  resident_id BIGINT NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  payment_method ENUM('CASH','UPI','BANK_TRANSFER','CARD','OTHER') NOT NULL,
  transaction_reference VARCHAR(120),
  payment_date DATE NOT NULL,
  attachment_path VARCHAR(512),
  verification_status ENUM('PENDING_VERIFICATION','VERIFIED','REJECTED','REVERSED') NOT NULL DEFAULT 'PENDING_VERIFICATION',
  verified_by BIGINT,
  verified_at TIMESTAMP NULL,
  rejection_reason VARCHAR(500),
  receipt_number VARCHAR(64) UNIQUE,
  idempotency_key VARCHAR(100) NOT NULL UNIQUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_verification (verification_status,payment_date),
  INDEX ix_payments (resident_id,payment_date),
  FOREIGN KEY (invoice_id,resident_id) REFERENCES invoices(invoice_id,resident_id),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (verified_by) REFERENCES users(user_id),
  CHECK (amount>0),
  CHECK ((verification_status IN ('VERIFIED','REVERSED')) = (receipt_number IS NOT NULL)),
  CHECK (verification_status NOT IN ('VERIFIED','REVERSED') OR (verified_by IS NOT NULL AND verified_at IS NOT NULL))
) ENGINE=InnoDB;

CREATE TABLE deposit_transactions (
  deposit_transaction_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  allocation_id BIGINT NOT NULL,
  resident_id BIGINT NOT NULL,
  transaction_type ENUM('RECEIPT','DEDUCTION','REFUND','REVERSAL') NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  reason VARCHAR(500),
  transaction_reference VARCHAR(120),
  transaction_date DATE NOT NULL,
  recorded_by BIGINT NOT NULL,
  reversal_of BIGINT UNIQUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (allocation_id,resident_id) REFERENCES allocations(allocation_id,resident_id),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (recorded_by) REFERENCES users(user_id),
  FOREIGN KEY (reversal_of) REFERENCES deposit_transactions(deposit_transaction_id),
  CHECK (amount>0),
  CHECK (transaction_type <> 'DEDUCTION' OR (reason IS NOT NULL AND CHAR_LENGTH(TRIM(reason))>0)),
  CHECK ((transaction_type='REVERSAL')=(reversal_of IS NOT NULL))
) ENGINE=InnoDB;

CREATE TABLE expenses (
  expense_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL,
  category ENUM('ELECTRICITY','WATER','INTERNET','FOOD_AND_GROCERIES','STAFF_SALARIES','CLEANING','MAINTENANCE','PROPERTY_RENT','FURNITURE','REPAIRS','OTHER') NOT NULL,
  description VARCHAR(1000) NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  expense_date DATE NOT NULL,
  vendor_name VARCHAR(150),
  payment_method ENUM('CASH','UPI','BANK_TRANSFER','CARD','OTHER') NOT NULL,
  transaction_reference VARCHAR(120),
  attachment_path VARCHAR(512),
  recorded_by BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_expenses (property_id,expense_date,category),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  FOREIGN KEY (recorded_by) REFERENCES users(user_id),
  CHECK (amount>0)
) ENGINE=InnoDB;

-- 15. Resident services
CREATE TABLE complaints (
  complaint_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  resident_id BIGINT NOT NULL,
  property_id BIGINT NOT NULL,
  allocation_id BIGINT NOT NULL,
  title VARCHAR(150) NOT NULL,
  category ENUM('WI_FI','ELECTRICITY','PLUMBING','WATER_SUPPLY','CLEANING','FOOD_QUALITY','FURNITURE','AC_OR_FAN','SECURITY','OTHER') NOT NULL,
  description VARCHAR(2000) NOT NULL,
  priority ENUM('LOW','MEDIUM','HIGH','URGENT') NOT NULL DEFAULT 'MEDIUM',
  complaint_status ENUM('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED','REOPENED') NOT NULL DEFAULT 'OPEN',
  attachment_path VARCHAR(512),
  assigned_to BIGINT,
  resolution_notes TEXT,
  resolution_rating TINYINT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resolved_at TIMESTAMP NULL,
  closed_at TIMESTAMP NULL,
  INDEX ix_complaints (property_id,complaint_status,priority),
  FOREIGN KEY (allocation_id,resident_id,property_id) REFERENCES allocations(allocation_id,resident_id,property_id),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  FOREIGN KEY (assigned_to) REFERENCES users(user_id),
  CHECK (resolution_rating BETWEEN 1 AND 5)
) ENGINE=InnoDB;

CREATE TABLE complaint_updates (
  update_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  complaint_id BIGINT NOT NULL,
  updated_by BIGINT NOT NULL,
  previous_status VARCHAR(25),
  new_status VARCHAR(25) NOT NULL,
  comment VARCHAR(2000),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_history (complaint_id,created_at),
  FOREIGN KEY (complaint_id) REFERENCES complaints(complaint_id),
  FOREIGN KEY (updated_by) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE food_menus (
  menu_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL,
  menu_date DATE NOT NULL,
  meal_type ENUM('BREAKFAST','LUNCH','EVENING_SNACKS','DINNER') NOT NULL,
  food_items TEXT NOT NULL,
  serving_start_time TIME NOT NULL,
  serving_end_time TIME NOT NULL,
  dietary_information VARCHAR(500),
  availability_status ENUM('AVAILABLE','UNAVAILABLE') NOT NULL DEFAULT 'AVAILABLE',
  publication_status ENUM('DRAFT','PUBLISHED') NOT NULL DEFAULT 'DRAFT',
  UNIQUE (property_id,menu_date,meal_type),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  CHECK (serving_end_time>serving_start_time)
) ENGINE=InnoDB;

CREATE TABLE food_feedback (
  feedback_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  menu_id BIGINT NOT NULL,
  resident_id BIGINT NOT NULL,
  rating TINYINT NOT NULL,
  comments VARCHAR(1000),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (menu_id,resident_id),
  FOREIGN KEY (menu_id) REFERENCES food_menus(menu_id),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB;

CREATE TABLE leave_requests (
  leave_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  resident_id BIGINT NOT NULL,
  allocation_id BIGINT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  expected_return_date DATE NOT NULL,
  reason VARCHAR(500) NOT NULL,
  contact_number VARCHAR(20),
  leave_status ENUM('PENDING','APPROVED','REJECTED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'PENDING',
  reviewed_by BIGINT,
  decision_reason VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_leave (resident_id,leave_status,start_date,end_date),
  FOREIGN KEY (allocation_id,resident_id) REFERENCES allocations(allocation_id,resident_id),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (reviewed_by) REFERENCES users(user_id),
  CHECK (end_date>=start_date AND expected_return_date>=end_date)
) ENGINE=InnoDB;

CREATE TABLE visitors (
  visitor_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  resident_id BIGINT NOT NULL,
  property_id BIGINT NOT NULL,
  visitor_name VARCHAR(120) NOT NULL,
  visitor_phone VARCHAR(20),
  visit_purpose VARCHAR(300) NOT NULL,
  expected_arrival DATETIME NOT NULL,
  check_in_at TIMESTAMP NULL,
  check_out_at TIMESTAMP NULL,
  visitor_status ENUM('REQUESTED','APPROVED','REJECTED','CHECKED_IN','CHECKED_OUT','CANCELLED') NOT NULL DEFAULT 'REQUESTED',
  approved_by BIGINT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_visits (property_id,visitor_status,expected_arrival),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  FOREIGN KEY (approved_by) REFERENCES users(user_id),
  CHECK (check_out_at IS NULL OR (check_in_at IS NOT NULL AND check_out_at>=check_in_at)),
  CHECK (visitor_status <> 'CHECKED_IN' OR (check_in_at IS NOT NULL AND check_out_at IS NULL)),
  CHECK (visitor_status <> 'CHECKED_OUT' OR check_out_at IS NOT NULL)
) ENGINE=InnoDB;

-- 21. Communication, settings and security
CREATE TABLE announcements (
  announcement_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL,
  title VARCHAR(180) NOT NULL,
  message TEXT NOT NULL,
  category ENUM('GENERAL','RENT_REMINDER','FOOD_MENU_UPDATE','MAINTENANCE','UTILITY_INTERRUPTION','HOLIDAY','PROPERTY_RULES','EMERGENCY_INFORMATION') NOT NULL,
  priority ENUM('LOW','MEDIUM','HIGH','URGENT') NOT NULL DEFAULT 'MEDIUM',
  published_by BIGINT NOT NULL,
  published_at TIMESTAMP NULL,
  expires_at TIMESTAMP NULL,
  publication_status ENUM('DRAFT','PUBLISHED','ARCHIVED') NOT NULL DEFAULT 'DRAFT',
  INDEX ix_announcements (property_id,publication_status,published_at),
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  FOREIGN KEY (published_by) REFERENCES users(user_id),
  CHECK (publication_status <> 'PUBLISHED' OR published_at IS NOT NULL),
  CHECK (expires_at>published_at)
) ENGINE=InnoDB;

CREATE TABLE notifications (
  notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  notification_type VARCHAR(60) NOT NULL,
  title VARCHAR(180) NOT NULL,
  message TEXT NOT NULL,
  related_record_id BIGINT,
  deduplication_key VARCHAR(191) UNIQUE,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  read_at TIMESTAMP NULL,
  INDEX ix_unread (user_id,is_read,created_at),
  FOREIGN KEY (user_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE checkout_requests (
  checkout_request_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  allocation_id BIGINT NOT NULL,
  resident_id BIGINT NOT NULL,
  requested_checkout_date DATE NOT NULL,
  reason VARCHAR(500),
  notice_period_status ENUM('PENDING','MET','SHORT','WAIVED') NOT NULL DEFAULT 'PENDING',
  request_status ENUM('PENDING','APPROVED','REJECTED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'PENDING',
  reviewed_by BIGINT,
  decision_reason VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  completed_at TIMESTAMP NULL,
  open_for BIGINT GENERATED ALWAYS AS (IF(request_status IN ('PENDING','APPROVED'),allocation_id,NULL)) STORED UNIQUE,
  FOREIGN KEY (allocation_id,resident_id) REFERENCES allocations(allocation_id,resident_id),
  FOREIGN KEY (resident_id) REFERENCES users(user_id),
  FOREIGN KEY (reviewed_by) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE property_settings (
  setting_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  property_id BIGINT NOT NULL UNIQUE,
  rent_due_day TINYINT UNSIGNED NOT NULL DEFAULT 5,
  default_security_deposit DECIMAL(12,2) NOT NULL DEFAULT 0,
  late_fee_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  late_fee_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  grace_period_days SMALLINT UNSIGNED NOT NULL DEFAULT 5,
  default_notice_period_days SMALLINT UNSIGNED NOT NULL DEFAULT 30,
  reservation_expiry_hours SMALLINT UNSIGNED NOT NULL DEFAULT 48,
  visitor_start_time TIME NOT NULL DEFAULT '08:00:00',
  visitor_end_time TIME NOT NULL DEFAULT '20:00:00',
  currency CHAR(3) NOT NULL DEFAULT 'INR',
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (property_id) REFERENCES properties(property_id),
  CHECK (rent_due_day BETWEEN 1 AND 31),
  CHECK (reservation_expiry_hours>0),
  CHECK (visitor_end_time>visitor_start_time),
  CHECK (late_fee_amount>=0 AND default_security_deposit>=0)
) ENGINE=InnoDB;

CREATE TABLE password_reset_tokens (
  token_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  token_hash BINARY(32) NOT NULL UNIQUE,
  expires_at TIMESTAMP NOT NULL,
  used_at TIMESTAMP NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_token_expiry (expires_at),
  FOREIGN KEY (user_id) REFERENCES users(user_id),
  CHECK (expires_at>created_at),
  CHECK (used_at IS NULL OR (used_at>=created_at AND used_at<expires_at))
) ENGINE=InnoDB;

CREATE TABLE audit_logs (
  audit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  property_id BIGINT,
  action_type VARCHAR(80) NOT NULL,
  entity_type VARCHAR(80) NOT NULL,
  entity_id BIGINT,
  safe_change_summary VARCHAR(500) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_audit (property_id,created_at),
  FOREIGN KEY (user_id) REFERENCES users(user_id),
  FOREIGN KEY (property_id) REFERENCES properties(property_id)
) ENGINE=InnoDB;

-- Read-only verification. Count foreign key constraints once per relationship.
SELECT DATABASE() AS database_name,
  COUNT(*) AS total_tables, SUM(engine='InnoDB') AS innodb_tables,
  (SELECT COUNT(*) FROM information_schema.referential_constraints
    WHERE constraint_schema=DATABASE()) AS foreign_keys,
  (SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema=DATABASE() AND constraint_type='CHECK') AS check_constraints
FROM information_schema.tables
WHERE table_schema=DATABASE() AND table_type='BASE TABLE';
