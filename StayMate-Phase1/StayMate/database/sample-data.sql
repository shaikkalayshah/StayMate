-- StayMate • local demonstration only • MySQL 8.0.46
-- Run the whole file in a new Workbench connection after schema.sql.
-- Requires CREATE ROUTINE, EXECUTE and ALTER ROUTINE. No tables are deleted.
-- Only the temporary installer routine is removed. Demo accounts have no usable password.
USE staymate_db;
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;
SET @sm_old_zone = @@session.time_zone;
SET SESSION time_zone = '+05:30';
DROP PROCEDURE IF EXISTS sm_phase23_load_fictional_demo;
DELIMITER $$
CREATE PROCEDURE sm_phase23_load_fictional_demo()
SQL SECURITY INVOKER
seed: BEGIN
  DECLARE month_start DATE;
  DECLARE monday DATE;
  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    SET SESSION time_zone = @sm_old_zone;
    RESIGNAL;
  END;
  SET month_start = DATE_SUB(CURRENT_DATE, INTERVAL (DAYOFMONTH(CURRENT_DATE)-1) DAY);
  SET monday = DATE_SUB(CURRENT_DATE, INTERVAL WEEKDAY(CURRENT_DATE) DAY);
  START TRANSACTION;
  IF EXISTS (SELECT 1 FROM users)
     OR EXISTS (SELECT 1 FROM properties)
     OR EXISTS (SELECT 1 FROM property_managers)
     OR EXISTS (SELECT 1 FROM property_amenities)
     OR EXISTS (SELECT 1 FROM property_images)
     OR EXISTS (SELECT 1 FROM rooms)
     OR EXISTS (SELECT 1 FROM beds)
     OR EXISTS (SELECT 1 FROM resident_profiles)
     OR EXISTS (SELECT 1 FROM accommodation_requests)
     OR EXISTS (SELECT 1 FROM allocations)
     OR EXISTS (SELECT 1 FROM invoices)
     OR EXISTS (SELECT 1 FROM payments)
     OR EXISTS (SELECT 1 FROM deposit_transactions)
     OR EXISTS (SELECT 1 FROM expenses)
     OR EXISTS (SELECT 1 FROM complaints)
     OR EXISTS (SELECT 1 FROM complaint_updates)
     OR EXISTS (SELECT 1 FROM food_menus)
     OR EXISTS (SELECT 1 FROM food_feedback)
     OR EXISTS (SELECT 1 FROM leave_requests)
     OR EXISTS (SELECT 1 FROM visitors)
     OR EXISTS (SELECT 1 FROM announcements)
     OR EXISTS (SELECT 1 FROM notifications)
     OR EXISTS (SELECT 1 FROM checkout_requests)
     OR EXISTS (SELECT 1 FROM property_settings)
     OR EXISTS (SELECT 1 FROM password_reset_tokens)
     OR EXISTS (SELECT 1 FROM audit_logs) THEN
    ROLLBACK;
    SELECT 'Skipped: database already contains records. Nothing inserted.' AS seed_result;
    LEAVE seed;
  END IF;

  INSERT INTO users (user_id,full_name,email,phone,password_hash,role,created_at,updated_at) VALUES
    (1, 'Meera Das', 'meera1@example.invalid', '0000000001', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'OWNER', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (2, 'Arjun Reddy', 'arjun2@example.invalid', '0000000002', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'OWNER', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (3, 'Kavita Sen', 'kavita3@example.invalid', '0000000003', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'MANAGER', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (4, 'Kiran Nair', 'kiran4@example.invalid', '0000000004', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'MANAGER', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (5, 'Dev Shah', 'dev5@example.invalid', '0000000005', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'MANAGER', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (6, 'Asha Roy', 'asha6@example.invalid', '0000000006', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (7, 'Harish Rao', 'harish7@example.invalid', '0000000007', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (8, 'Nisha Das', 'nisha8@example.invalid', '0000000008', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (9, 'Vivek Reddy', 'vivek9@example.invalid', '0000000009', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (10, 'Leela Sen', 'leela10@example.invalid', '0000000010', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (11, 'Charan Nair', 'charan11@example.invalid', '0000000011', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (12, 'Divya Shah', 'divya12@example.invalid', '0000000012', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (13, 'Gopal Roy', 'gopal13@example.invalid', '0000000013', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (14, 'Malini Rao', 'malini14@example.invalid', '0000000014', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (15, 'Rahul Das', 'rahul15@example.invalid', '0000000015', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (16, 'Sujith Reddy', 'sujith16@example.invalid', '0000000016', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (17, 'Uma Sen', 'uma17@example.invalid', '0000000017', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (18, 'Anjali Nair', 'anjali18@example.invalid', '0000000018', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (19, 'Bhaskar Shah', 'bhaskar19@example.invalid', '0000000019', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (20, 'Chitra Roy', 'chitra20@example.invalid', '0000000020', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (21, 'Deepak Rao', 'deepak21@example.invalid', '0000000021', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (22, 'Esha Das', 'esha22@example.invalid', '0000000022', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (23, 'Farhan Reddy', 'farhan23@example.invalid', '0000000023', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (24, 'Geeta Sen', 'geeta24@example.invalid', '0000000024', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (25, 'Hemant Nair', 'hemant25@example.invalid', '0000000025', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (26, 'Ishita Shah', 'ishita26@example.invalid', '0000000026', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (27, 'Jay Roy', 'jay27@example.invalid', '0000000027', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (28, 'Karthik Rao', 'karthik28@example.invalid', '0000000028', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (29, 'Lavanya Das', 'lavanya29@example.invalid', '0000000029', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (30, 'Madhu Reddy', 'madhu30@example.invalid', '0000000030', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (31, 'Naveen Sen', 'naveen31@example.invalid', '0000000031', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (32, 'Om Nair', 'om32@example.invalid', '0000000032', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (33, 'Priya Shah', 'priya33@example.invalid', '0000000033', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (34, 'Riya Roy', 'riya34@example.invalid', '0000000034', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (35, 'Sai Rao', 'sai35@example.invalid', '0000000035', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (36, 'Tara Das', 'tara36@example.invalid', '0000000036', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (37, 'Uday Reddy', 'uday37@example.invalid', '0000000037', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (38, 'Vani Sen', 'vani38@example.invalid', '0000000038', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (39, 'Yasmin Nair', 'yasmin39@example.invalid', '0000000039', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (40, 'Varun Shah', 'varun40@example.invalid', '0000000040', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (41, 'Anika Roy', 'anika41@example.invalid', '0000000041', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (42, 'Rohan Rao', 'rohan42@example.invalid', '0000000042', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (43, 'Latha Das', 'latha43@example.invalid', '0000000043', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (44, 'Manish Reddy', 'manish44@example.invalid', '0000000044', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (45, 'Keerthi Sen', 'keerthi45@example.invalid', '0000000045', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (46, 'Aditya Nair', 'aditya46@example.invalid', '0000000046', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH),
    (47, 'Ritu Shah', 'ritu47@example.invalid', '0000000047', CONCAT('!NO_LOGIN!',HEX(RANDOM_BYTES(32))), 'RESIDENT', month_start - INTERVAL 6 MONTH, month_start - INTERVAL 6 MONTH);

  INSERT INTO properties (property_id,owner_id,property_name,property_type,accommodation_category,address_line,locality,city,state,pin_code,food_available,publication_status,description,house_rules,created_at,updated_at) VALUES
    (1, 1, 'Amber Courtyard (Demo)', 'PG', 'MIXED', '1 Fictional Garden Lane', 'KPHB', 'Hyderabad', 'Telangana', '500072', 1, 'PUBLISHED', 'Fictional shared housing for local testing only.', 'Quiet hours from 10 pm to 6 am. Register guests at reception.', month_start - INTERVAL 5 MONTH, month_start - INTERVAL 5 MONTH),
    (2, 1, 'Sunrise House (Demo)', 'HOSTEL', 'MIXED', '2 Fictional Garden Lane', 'Madhurawada', 'Visakhapatnam', 'Andhra Pradesh', '530048', 1, 'PUBLISHED', 'Fictional shared housing for local testing only.', 'Quiet hours from 10 pm to 6 am. Register guests at reception.', month_start - INTERVAL 5 MONTH, month_start - INTERVAL 5 MONTH),
    (3, 2, 'Orchard Lofts (Demo)', 'CO_LIVING', 'MIXED', '3 Fictional Garden Lane', 'Gachibowli', 'Hyderabad', 'Telangana', '500032', 1, 'PUBLISHED', 'Fictional shared housing for local testing only.', 'Quiet hours from 10 pm to 6 am. Register guests at reception.', month_start - INTERVAL 5 MONTH, month_start - INTERVAL 5 MONTH);

  INSERT INTO property_settings(property_id,default_security_deposit) SELECT property_id,5000 FROM properties;
  INSERT INTO property_managers(property_id,manager_id,assigned_at) SELECT property_id,property_id+2,created_at FROM properties;

  INSERT INTO property_amenities (property_id,amenity_name) VALUES
    (1, 'Wi-Fi'),
    (1, 'Laundry'),
    (1, 'Drinking water'),
    (1, 'Housekeeping'),
    (1, 'Power backup'),
    (2, 'Wi-Fi'),
    (2, 'Laundry'),
    (2, 'Drinking water'),
    (2, 'Housekeeping'),
    (2, 'Power backup'),
    (3, 'Wi-Fi'),
    (3, 'Laundry'),
    (3, 'Drinking water'),
    (3, 'Housekeeping'),
    (3, 'Power backup');

  INSERT INTO rooms (room_id,property_id,room_number,floor_number,capacity,monthly_rent,security_deposit,ac_available,attached_bathroom,created_at) VALUES
    (1, 1, '101', 1, 3, 6500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (2, 1, '102', 1, 3, 7500, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (3, 1, '103', 1, 3, 6500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (4, 1, '104', 1, 3, 7500, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (5, 1, '105', 1, 3, 6500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (6, 1, '106', 1, 3, 7500, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (7, 1, '107', 1, 3, 6500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (8, 1, '108', 1, 3, 7500, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (9, 2, '101', 1, 3, 7000, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (10, 2, '102', 1, 3, 8000, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (11, 2, '103', 1, 3, 7000, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (12, 2, '104', 1, 3, 8000, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (13, 2, '105', 1, 3, 7000, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (14, 2, '106', 1, 3, 8000, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (15, 2, '107', 1, 3, 7000, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (16, 2, '108', 1, 3, 8000, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (17, 3, '101', 1, 3, 7500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (18, 3, '102', 1, 3, 8500, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (19, 3, '103', 1, 3, 7500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (20, 3, '104', 1, 3, 8500, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (21, 3, '105', 1, 3, 7500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (22, 3, '106', 1, 3, 8500, 5000, 1, 1, month_start - INTERVAL 5 MONTH),
    (23, 3, '107', 1, 3, 7500, 5000, 0, 1, month_start - INTERVAL 5 MONTH),
    (24, 3, '108', 1, 3, 8500, 5000, 1, 1, month_start - INTERVAL 5 MONTH);

  INSERT INTO beds (bed_id,room_id,property_id,bed_number,bed_status,created_at) VALUES
    (1, 1, 1, '101A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (2, 1, 1, '101B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (3, 1, 1, '101C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (4, 2, 1, '102A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (5, 2, 1, '102B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (6, 2, 1, '102C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (7, 3, 1, '103A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (8, 3, 1, '103B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (9, 3, 1, '103C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (10, 4, 1, '104A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (11, 4, 1, '104B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (12, 4, 1, '104C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (13, 5, 1, '105A', 'RESERVED', month_start - INTERVAL 5 MONTH),
    (14, 5, 1, '105B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (15, 5, 1, '105C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (16, 6, 1, '106A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (17, 6, 1, '106B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (18, 6, 1, '106C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (19, 7, 1, '107A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (20, 7, 1, '107B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (21, 7, 1, '107C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (22, 8, 1, '108A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (23, 8, 1, '108B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (24, 8, 1, '108C', 'MAINTENANCE', month_start - INTERVAL 5 MONTH),
    (25, 9, 2, '101A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (26, 9, 2, '101B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (27, 9, 2, '101C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (28, 10, 2, '102A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (29, 10, 2, '102B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (30, 10, 2, '102C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (31, 11, 2, '103A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (32, 11, 2, '103B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (33, 11, 2, '103C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (34, 12, 2, '104A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (35, 12, 2, '104B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (36, 12, 2, '104C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (37, 13, 2, '105A', 'RESERVED', month_start - INTERVAL 5 MONTH),
    (38, 13, 2, '105B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (39, 13, 2, '105C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (40, 14, 2, '106A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (41, 14, 2, '106B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (42, 14, 2, '106C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (43, 15, 2, '107A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (44, 15, 2, '107B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (45, 15, 2, '107C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (46, 16, 2, '108A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (47, 16, 2, '108B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (48, 16, 2, '108C', 'MAINTENANCE', month_start - INTERVAL 5 MONTH),
    (49, 17, 3, '101A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (50, 17, 3, '101B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (51, 17, 3, '101C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (52, 18, 3, '102A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (53, 18, 3, '102B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (54, 18, 3, '102C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (55, 19, 3, '103A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (56, 19, 3, '103B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (57, 19, 3, '103C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (58, 20, 3, '104A', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (59, 20, 3, '104B', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (60, 20, 3, '104C', 'OCCUPIED', month_start - INTERVAL 5 MONTH),
    (61, 21, 3, '105A', 'RESERVED', month_start - INTERVAL 5 MONTH),
    (62, 21, 3, '105B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (63, 21, 3, '105C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (64, 22, 3, '106A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (65, 22, 3, '106B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (66, 22, 3, '106C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (67, 23, 3, '107A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (68, 23, 3, '107B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (69, 23, 3, '107C', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (70, 24, 3, '108A', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (71, 24, 3, '108B', 'AVAILABLE', month_start - INTERVAL 5 MONTH),
    (72, 24, 3, '108C', 'MAINTENANCE', month_start - INTERVAL 5 MONTH);

  INSERT INTO allocations (allocation_id,resident_id,property_id,bed_id,agreed_monthly_rent,agreed_security_deposit,joining_date,created_by,created_at) VALUES
    (1, 6, 1, 1, 6500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (2, 7, 1, 2, 6500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (3, 8, 1, 3, 6500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (4, 9, 1, 4, 7500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (5, 10, 1, 5, 7500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (6, 11, 1, 6, 7500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (7, 12, 1, 7, 6500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (8, 13, 1, 8, 6500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (9, 14, 1, 9, 6500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (10, 15, 1, 10, 7500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (11, 16, 1, 11, 7500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (12, 17, 1, 12, 7500, 5000, month_start - INTERVAL 3 MONTH, 3, month_start - INTERVAL 3 MONTH),
    (13, 18, 2, 25, 7000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (14, 19, 2, 26, 7000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (15, 20, 2, 27, 7000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (16, 21, 2, 28, 8000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (17, 22, 2, 29, 8000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (18, 23, 2, 30, 8000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (19, 24, 2, 31, 7000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (20, 25, 2, 32, 7000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (21, 26, 2, 33, 7000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (22, 27, 2, 34, 8000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (23, 28, 2, 35, 8000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (24, 29, 2, 36, 8000, 5000, month_start - INTERVAL 3 MONTH, 4, month_start - INTERVAL 3 MONTH),
    (25, 30, 3, 49, 7500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (26, 31, 3, 50, 7500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (27, 32, 3, 51, 7500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (28, 33, 3, 52, 8500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (29, 34, 3, 53, 8500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (30, 35, 3, 54, 8500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (31, 36, 3, 55, 7500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (32, 37, 3, 56, 7500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (33, 38, 3, 57, 7500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (34, 39, 3, 58, 8500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (35, 40, 3, 59, 8500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH),
    (36, 41, 3, 60, 8500, 5000, month_start - INTERVAL 3 MONTH, 5, month_start - INTERVAL 3 MONTH);

  INSERT INTO accommodation_requests (resident_id,property_id,preferred_sharing_type,expected_check_in_date,expected_duration,request_status,reserved_bed_id,reservation_expires_at,reviewed_by) VALUES
    (41, 1, 3, CURDATE()+INTERVAL 1 DAY, '6 months', 'APPROVED', 13, NOW()+INTERVAL 48 HOUR, 3),
    (44, 1, 3, CURDATE()+INTERVAL 7 DAY, '3 months', 'PENDING', NULL, NULL, NULL),
    (42, 2, 3, CURDATE()+INTERVAL 1 DAY, '6 months', 'APPROVED', 37, NOW()+INTERVAL 48 HOUR, 4),
    (45, 2, 3, CURDATE()+INTERVAL 7 DAY, '3 months', 'PENDING', NULL, NULL, NULL),
    (43, 3, 3, CURDATE()+INTERVAL 1 DAY, '6 months', 'APPROVED', 61, NOW()+INTERVAL 48 HOUR, 5),
    (46, 3, 3, CURDATE()+INTERVAL 7 DAY, '3 months', 'PENDING', NULL, NULL, NULL);

  INSERT INTO resident_profiles(user_id,occupation,verification_status)
    SELECT user_id,IF(MOD(user_id,2)=0,'EMPLOYEE','STUDENT'),IF(user_id<=41,'VERIFIED','PENDING')
    FROM users WHERE role='RESIDENT';
  INSERT INTO deposit_transactions(allocation_id,resident_id,transaction_type,amount,transaction_date,recorded_by,created_at)
    SELECT allocation_id,resident_id,'RECEIPT',agreed_security_deposit,joining_date,created_by,joining_date FROM allocations;

  -- Two previous months and the current month. Current invoices have an extended deadline.
  INSERT INTO invoices(invoice_number,resident_id,property_id,allocation_id,billing_month,base_rent,paid_amount,due_date,invoice_status,created_at,updated_at)
    SELECT CONCAT('DEMO-',m,'-',allocation_id),resident_id,property_id,allocation_id,
      month_start - INTERVAL m MONTH,agreed_monthly_rent,
      CASE WHEN m=2 OR MOD(allocation_id,4)=1 THEN agreed_monthly_rent
           WHEN m=0 AND MOD(allocation_id,4)=2 THEN agreed_monthly_rent/2 ELSE 0 END,
      IF(m=0,GREATEST(month_start+INTERVAL 4 DAY,CURDATE()+INTERVAL 2 DAY),
         month_start - INTERVAL m MONTH + INTERVAL 4 DAY),
      CASE WHEN m=2 OR MOD(allocation_id,4)=1 THEN 'PAID' WHEN m=1 THEN 'OVERDUE'
           WHEN MOD(allocation_id,4)=2 THEN 'PARTIALLY_PAID' ELSE 'UNPAID' END,
      month_start - INTERVAL m MONTH,month_start - INTERVAL m MONTH
    FROM allocations CROSS JOIN (SELECT 2 m UNION ALL SELECT 1 UNION ALL SELECT 0) months_list;

  INSERT INTO payments(invoice_id,resident_id,amount,payment_method,transaction_reference,payment_date,
      verification_status,verified_by,verified_at,receipt_number,idempotency_key,created_at)
    SELECT invoice_id,resident_id,paid_amount,'UPI',CONCAT('TEST-UPI-',invoice_id),billing_month,
      'VERIFIED',property_id+2,billing_month,CONCAT('DEMO-R-',invoice_id),CONCAT('test-paid-',invoice_id),billing_month
    FROM invoices WHERE paid_amount>0;
  INSERT INTO payments(invoice_id,resident_id,amount,payment_method,transaction_reference,payment_date,idempotency_key)
    SELECT invoice_id,resident_id,outstanding_amount,'BANK_TRANSFER',CONCAT('TEST-TXN-',invoice_id),
      CURDATE(),CONCAT('test-pending-',invoice_id)
    FROM invoices WHERE invoice_status='UNPAID' AND MOD(allocation_id,4)=3;
  INSERT INTO expenses(property_id,category,description,amount,expense_date,payment_method,recorded_by,created_at)
    SELECT property_id,cat,CONCAT('Demo monthly ',LOWER(cat)),cost+property_id*100,
      month_start - INTERVAL m MONTH,'BANK_TRANSFER',owner_id,month_start - INTERVAL m MONTH
    FROM properties CROSS JOIN (SELECT 0 m UNION ALL SELECT 1 UNION ALL SELECT 2) mo
    CROSS JOIN (SELECT 'ELECTRICITY' cat,3200 cost UNION ALL SELECT 'INTERNET',1200 UNION ALL SELECT 'CLEANING',2500) costs;

  INSERT INTO complaints(resident_id,property_id,allocation_id,title,category,description,priority,
    complaint_status,assigned_to,created_at,resolved_at,resolution_notes)
    SELECT resident_id,property_id,allocation_id,
      ELT(k,'Slow Wi-Fi','Leaking tap','Light flickers','Desk repair','Fan noise','Dust in corridor'),
      ELT(k,'WI_FI','PLUMBING','ELECTRICITY','FURNITURE','AC_OR_FAN','CLEANING'),
      ELT(k,'Connection drops during calls.','Tap drips even when closed.','Please inspect the study light.',
      'The desk leg is loose.','Ceiling fan makes a rattling sound.','Please clean the corridor near the stairs.'),
      IF(k=3,'HIGH','MEDIUM'),ELT(k,'OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','OPEN','RESOLVED'),
      IF(k IN (1,5),NULL,property_id+2),NOW()-INTERVAL 3 DAY,
      IF(k IN (4,6),NOW()-INTERVAL 1 DAY,NULL),CASE k WHEN 4 THEN 'Desk leg secured.' WHEN 6 THEN 'Corridor cleaned.' END
    FROM (SELECT a.*,MOD(allocation_id-1,12)+1 AS k FROM allocations a) x WHERE k<=6;
  INSERT INTO complaint_updates(complaint_id,updated_by,new_status,comment,created_at)
    SELECT complaint_id,resident_id,'OPEN',description,created_at FROM complaints;
  INSERT INTO complaint_updates(complaint_id,updated_by,previous_status,new_status,comment,created_at)
    SELECT complaint_id,assigned_to,'OPEN','ASSIGNED','Assigned to property manager.',created_at+INTERVAL 1 HOUR FROM complaints WHERE assigned_to IS NOT NULL;
  INSERT INTO complaint_updates(complaint_id,updated_by,previous_status,new_status,comment,created_at)
    SELECT complaint_id,assigned_to,'ASSIGNED','IN_PROGRESS','Work started.',created_at+INTERVAL 2 HOUR FROM complaints WHERE complaint_status IN ('IN_PROGRESS','RESOLVED');
  INSERT INTO complaint_updates(complaint_id,updated_by,previous_status,new_status,comment,created_at)
    SELECT complaint_id,assigned_to,'IN_PROGRESS','RESOLVED',resolution_notes,resolved_at FROM complaints WHERE resolved_at IS NOT NULL;

  -- Full Monday-Sunday week plus last Sunday's dinner for feedback.
  INSERT INTO food_menus(property_id,menu_date,meal_type,food_items,serving_start_time,serving_end_time,publication_status)
    SELECT property_id,monday+INTERVAL n DAY,meal,
      CASE meal
        WHEN 'BREAKFAST' THEN ELT(n+1,'Idli and chutney','Poha','Dosa and sambar','Upma','Pongal','Uttapam','Aloo paratha')
        WHEN 'LUNCH' THEN IF(MOD(n,2)=0,'Rice, dal and beans','Chapati, chana and curd')
        WHEN 'EVENING_SNACKS' THEN IF(MOD(n,2)=0,'Tea and roasted gram','Fruit and buttermilk')
        ELSE IF(MOD(n,2)=0,'Roti and paneer curry','Vegetable pulao and raita') END,
      t1,t2,'PUBLISHED'
    FROM properties CROSS JOIN (SELECT -1 n UNION ALL SELECT 0 UNION ALL SELECT 1 UNION ALL SELECT 2
      UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6) days_list
    CROSS JOIN (SELECT 'BREAKFAST' meal,'07:00' t1,'09:00' t2 UNION ALL SELECT 'LUNCH','12:00','14:00'
      UNION ALL SELECT 'EVENING_SNACKS','16:00','17:00' UNION ALL SELECT 'DINNER','19:30','21:00') slots
    WHERE n>=0 OR meal='DINNER';
  INSERT INTO food_feedback(menu_id,resident_id,rating,comments)
    SELECT menu_id,resident_id,3+MOD(allocation_id,3),IF(MOD(allocation_id,3)=0,'Could use less salt.','Enjoyed the pulao.')
    FROM food_menus JOIN allocations USING(property_id) WHERE menu_date<monday;
  INSERT INTO leave_requests(resident_id,allocation_id,start_date,end_date,expected_return_date,reason,leave_status,reviewed_by)
    SELECT resident_id,allocation_id,CURDATE()+INTERVAL 3 DAY,CURDATE()+INTERVAL 5 DAY,CURDATE()+INTERVAL 6 DAY,
      'Family visit',IF(MOD(allocation_id,2)=0,'PENDING','APPROVED'),IF(MOD(allocation_id,2)=0,NULL,created_by)
    FROM allocations WHERE MOD(allocation_id-1,12)<2;
  INSERT INTO visitors(resident_id,property_id,visitor_name,visit_purpose,expected_arrival,visitor_status,approved_by)
    SELECT resident_id,property_id,IF(MOD(allocation_id,2)=0,'Sam Das','Tara Roy'),'Family visit',
      CURDATE()+INTERVAL 1 DAY+INTERVAL 14 HOUR,IF(MOD(allocation_id,2)=0,'REQUESTED','APPROVED'),IF(MOD(allocation_id,2)=0,NULL,created_by)
    FROM allocations WHERE MOD(allocation_id-1,12) IN (2,3);
  INSERT INTO announcements(property_id,title,message,category,published_by,published_at,expires_at,publication_status)
    SELECT property_id,'Weekly menu available','See the food menu for serving times.','FOOD_MENU_UPDATE',
      property_id+2,NOW(),NOW()+INTERVAL 7 DAY,'PUBLISHED' FROM properties;
  INSERT INTO notifications(user_id,notification_type,title,message,related_record_id,deduplication_key)
    SELECT resident_id,'ANNOUNCEMENT',title,message,announcement_id,CONCAT('demo-news-',resident_id)
    FROM allocations JOIN announcements USING(property_id);
  INSERT INTO notifications(user_id,notification_type,title,message,related_record_id,deduplication_key)
    SELECT resident_id,'RESERVATION','Bed reserved','Check in within 48 hours.',request_id,CONCAT('demo-bed-',resident_id)
    FROM accommodation_requests WHERE request_status='APPROVED';
  INSERT INTO notifications(user_id,notification_type,title,message,related_record_id,deduplication_key)
    SELECT resident_id,'INVOICE','Monthly rent invoice',invoice_number,invoice_id,CONCAT('demo-invoice-',invoice_id)
    FROM invoices WHERE billing_month=month_start;
  INSERT INTO audit_logs(user_id,property_id,action_type,entity_type,entity_id,safe_change_summary)
    SELECT owner_id,property_id,'DEMO_SETUP','PROPERTY',property_id,'Fictional local demonstration records loaded.' FROM properties;

  IF (SELECT COUNT(*) FROM beds)<>72 OR (SELECT COUNT(*) FROM invoices)<>108
     OR EXISTS (SELECT 1 FROM invoices i WHERE i.paid_amount<>COALESCE(
         (SELECT SUM(p.amount) FROM payments p WHERE p.invoice_id=i.invoice_id AND p.verification_status='VERIFIED'),0))
     OR EXISTS (SELECT 1 FROM beds b LEFT JOIN allocations a ON a.active_bed=b.bed_id
         LEFT JOIN accommodation_requests r ON r.live_reservation=b.bed_id
         WHERE (b.bed_status='OCCUPIED')<>(a.allocation_id IS NOT NULL)
            OR (b.bed_status='RESERVED')<>(r.request_id IS NOT NULL)) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Demo validation failed. Rolling back.';
  END IF;
  COMMIT;
  SELECT 'Demo records inserted and validated.' AS seed_result;
END$$
DELIMITER ;
CALL sm_phase23_load_fictional_demo();
DROP PROCEDURE sm_phase23_load_fictional_demo;
SET SESSION time_zone = @sm_old_zone;

SELECT (SELECT COUNT(*) FROM users WHERE role='OWNER') AS owners,
       (SELECT COUNT(*) FROM users WHERE role='MANAGER') AS managers,
       (SELECT COUNT(*) FROM users WHERE role='RESIDENT') AS residents,
       (SELECT COUNT(*) FROM properties) AS properties,
       (SELECT COUNT(*) FROM rooms) AS rooms,
       (SELECT COUNT(*) FROM beds) AS beds,
       (SELECT COUNT(*) FROM invoices) AS invoices,
       (SELECT COUNT(*) FROM complaints) AS complaints;
SELECT bed_status,COUNT(*) AS beds FROM beds GROUP BY bed_status;
SELECT invoice_status,COUNT(*) AS invoices,SUM(outstanding_amount) AS outstanding_inr FROM invoices GROUP BY invoice_status;
