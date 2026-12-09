-- ============================================================================
-- Rename the four status columns so that no two tables share one name.
-- Database: dssc_reservation_db          MySQL 8.0.16 or newer
--
--   classroom.status    -> classroom.classroom_status     ('Active'/'Inactive')
--   equipment.status    -> equipment.equipment_status     ('Active'/'Inactive')
--   user.status         -> user.account_status            ('Active'/'Inactive')
--   reservation.status  -> reservation.reservation_status ('Pending'/'Approved'/
--                                                          'Rejected'/'Cancelled')
--
-- The three inventory/account columns mean "record is usable".
-- The reservation column means "step in the approval flow".
-- Only the column names change. The values, the CHECK constraints and the
-- indexes stay; MySQL moves a renamed column inside its indexes itself.
--
-- Every step checks information_schema first, so running the script twice is
-- safe and an already renamed database is left alone.
--
-- Use this file only on an EXISTING database. A fresh install gets the new
-- names directly from 01_schema.sql or dumps/dssc_reservation_db.sql.
-- ============================================================================

USE dssc_reservation_db;

-- 1. classroom.status -> classroom.classroom_status ------------------------
SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db'
       AND table_name = 'classroom'
       AND column_name = 'status') > 0,
    'ALTER TABLE classroom RENAME COLUMN status TO classroom_status',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. equipment.status -> equipment.equipment_status ------------------------
SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db'
       AND table_name = 'equipment'
       AND column_name = 'status') > 0,
    'ALTER TABLE equipment RENAME COLUMN status TO equipment_status',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. user.status -> user.account_status ------------------------------------
SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db'
       AND table_name = 'user'
       AND column_name = 'status') > 0,
    'ALTER TABLE user RENAME COLUMN status TO account_status',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4. reservation.status -> reservation.reservation_status ------------------
SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db'
       AND table_name = 'reservation'
       AND column_name = 'status') > 0,
    'ALTER TABLE reservation RENAME COLUMN status TO reservation_status',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. Refresh the read model so its column is named reservation_status too.
CREATE OR REPLACE VIEW v_reservation_overview AS
SELECT
    r.reservation_id,
    r.reservation_code,
    r.user_id,
    u.full_name            AS user_name,
    u.school_id            AS user_school_id,
    ro.role_name           AS user_role,
    r.reservation_type,
    r.purpose,
    r.reservation_status,
    r.admin_remarks,
    r.created_at,
    r.updated_at,
    r.reviewed_by,
    rv.full_name           AS reviewer_name,
    r.reviewed_at,
    cr.classroom_id,
    c.classroom_name,
    c.classroom_code,
    c.capacity             AS classroom_capacity,
    cr.reservation_date,
    cr.start_time,
    cr.end_time,
    er.borrow_date,
    er.borrow_time,
    er.return_date,
    er.return_time
FROM reservation r
JOIN user u            ON u.user_id = r.user_id
JOIN role ro           ON ro.role_id = u.role_id
LEFT JOIN user rv      ON rv.user_id = r.reviewed_by
LEFT JOIN classroom_reservation cr ON cr.reservation_id = r.reservation_id
LEFT JOIN classroom c  ON c.classroom_id = cr.classroom_id
LEFT JOIN equipment_reservation er ON er.reservation_id = r.reservation_id;
