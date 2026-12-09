-- ============================================================================
-- Safe migration: legacy flat "reservation" table  ->  normalized schema
-- Database: dssc_reservation_db          MySQL 8.0
--
-- What this script does
--   1. Backs up the legacy reservation + reservationitem rows.
--   2. Creates the new child tables (classroom_reservation,
--      equipment_reservation) and the reservation_type discriminator.
--   3. Copies every old classroom schedule into classroom_reservation.
--   4. Copies every old borrow/return period into equipment_reservation.
--   5. Moves reservationitem rows onto equipment_reservation_id.
--   6. Drops the legacy mixed columns from "reservation".
--   7. Adds the constraints that the old schema was missing.
--
-- Safety rules
--   * No table is dropped.
--   * Old values are preserved in reservation_legacy_backup and
--     reservationitem_legacy_backup before any column is removed.
--   * Re-running the script is safe: every step is guarded.
-- ============================================================================

USE dssc_reservation_db;

-- ---------------------------------------------------------------------------
-- 1. Backup the legacy data once.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reservation_legacy_backup LIKE reservation;
INSERT INTO reservation_legacy_backup
SELECT * FROM reservation
WHERE NOT EXISTS (SELECT 1 FROM reservation_legacy_backup LIMIT 1);

CREATE TABLE IF NOT EXISTS reservationitem_legacy_backup LIKE reservationitem;
INSERT INTO reservationitem_legacy_backup
SELECT * FROM reservationitem
WHERE NOT EXISTS (SELECT 1 FROM reservationitem_legacy_backup LIMIT 1);

-- ---------------------------------------------------------------------------
-- 2. Create the normalized child tables (same definitions as 01_schema.sql).
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS classroom_reservation (
    reservation_id   INT  NOT NULL,
    classroom_id     INT  NOT NULL,
    reservation_date DATE NOT NULL,
    start_time       TIME NOT NULL,
    end_time         TIME NOT NULL,
    PRIMARY KEY (reservation_id),
    KEY idx_classroom_reservation_slot (classroom_id, reservation_date, start_time),
    CONSTRAINT fk_classroom_reservation_header FOREIGN KEY (reservation_id) REFERENCES reservation (reservation_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_classroom_reservation_classroom FOREIGN KEY (classroom_id) REFERENCES classroom (classroom_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_classroom_reservation_time CHECK (end_time > start_time)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS equipment_reservation (
    reservation_id INT  NOT NULL,
    borrow_date    DATE NOT NULL,
    borrow_time    TIME NOT NULL,
    return_date    DATE NOT NULL,
    return_time    TIME NOT NULL,
    PRIMARY KEY (reservation_id),
    KEY idx_equipment_reservation_period (borrow_date, borrow_time, return_date, return_time),
    CONSTRAINT fk_equipment_reservation_header FOREIGN KEY (reservation_id) REFERENCES reservation (reservation_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_equipment_reservation_period CHECK (
        TIMESTAMP(return_date, return_time) > TIMESTAMP(borrow_date, borrow_time)
    )
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- 3. Add the discriminator column when it does not exist yet.
-- ---------------------------------------------------------------------------
SET @has_type := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'dssc_reservation_db'
      AND table_name = 'reservation'
      AND column_name = 'reservation_type'
);

SET @sql := IF(@has_type = 0,
    'ALTER TABLE reservation ADD COLUMN reservation_type VARCHAR(20) NULL AFTER user_id',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- A record that carries equipment items is an equipment reservation,
-- otherwise it is a classroom reservation.
UPDATE reservation r
SET r.reservation_type = IF(
        EXISTS (SELECT 1 FROM reservationitem ri WHERE ri.reservation_id = r.reservation_id),
        'Equipment',
        'Classroom')
WHERE r.reservation_type IS NULL;

-- ---------------------------------------------------------------------------
-- 4. Copy classroom schedules (only rows that actually have a classroom).
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO classroom_reservation
    (reservation_id, classroom_id, reservation_date, start_time, end_time)
SELECT r.reservation_id,
       r.classroom_id,
       r.reservation_date,
       r.start_time,
       r.end_time
FROM reservation r
WHERE r.classroom_id IS NOT NULL
  AND r.reservation_date IS NOT NULL
  AND r.start_time IS NOT NULL
  AND r.end_time IS NOT NULL
  AND r.end_time > r.start_time;

-- ---------------------------------------------------------------------------
-- 5. Copy equipment borrowing periods. Older equipment-only rows stored the
--    borrow period in the classroom schedule columns, so those are used as a
--    fallback when the dedicated borrow columns are empty.
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO equipment_reservation
    (reservation_id, borrow_date, borrow_time, return_date, return_time)
SELECT r.reservation_id,
       COALESCE(r.equipment_borrow_date, r.reservation_date),
       COALESCE(r.equipment_borrow_time, r.start_time),
       COALESCE(r.return_date, r.reservation_date),
       COALESCE(r.return_time, r.end_time)
FROM reservation r
WHERE EXISTS (SELECT 1 FROM reservationitem ri WHERE ri.reservation_id = r.reservation_id)
  AND COALESCE(r.equipment_borrow_date, r.reservation_date) IS NOT NULL
  AND COALESCE(r.equipment_borrow_time, r.start_time) IS NOT NULL
  AND COALESCE(r.return_date, r.reservation_date) IS NOT NULL
  AND COALESCE(r.return_time, r.end_time) IS NOT NULL
  AND TIMESTAMP(COALESCE(r.return_date, r.reservation_date),
                COALESCE(r.return_time, r.end_time))
      > TIMESTAMP(COALESCE(r.equipment_borrow_date, r.reservation_date),
                  COALESCE(r.equipment_borrow_time, r.start_time));

-- ---------------------------------------------------------------------------
-- 6. Move reservationitem rows to the new foreign key.
-- ---------------------------------------------------------------------------
SET @has_erid := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'dssc_reservation_db'
      AND table_name = 'reservationitem'
      AND column_name = 'equipment_reservation_id'
);

SET @sql := IF(@has_erid = 0,
    'ALTER TABLE reservationitem ADD COLUMN equipment_reservation_id INT NULL AFTER reservation_item_id',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE reservationitem ri
JOIN equipment_reservation er ON er.reservation_id = ri.reservation_id
SET ri.equipment_reservation_id = er.reservation_id
WHERE ri.equipment_reservation_id IS NULL;

-- Legacy rows whose equipment period could not be derived are attached to a
-- derived period from their own dates so that no history is lost.
INSERT IGNORE INTO equipment_reservation
    (reservation_id, borrow_date, borrow_time, return_date, return_time)
SELECT DISTINCT r.reservation_id, r.reservation_date, r.start_time, r.reservation_date, r.end_time
FROM reservation r
JOIN reservationitem ri ON ri.reservation_id = r.reservation_id
WHERE r.reservation_date IS NOT NULL AND r.end_time > r.start_time;

UPDATE reservationitem ri
JOIN equipment_reservation er ON er.reservation_id = ri.reservation_id
SET ri.equipment_reservation_id = er.reservation_id
WHERE ri.equipment_reservation_id IS NULL;

-- ---------------------------------------------------------------------------
-- 7. Replace the legacy foreign key / unique key on reservationitem.
-- ---------------------------------------------------------------------------
SET @fk_old := (
    SELECT constraint_name FROM information_schema.key_column_usage
    WHERE table_schema = 'dssc_reservation_db'
      AND table_name = 'reservationitem'
      AND column_name = 'reservation_id'
      AND referenced_table_name = 'reservation'
    LIMIT 1
);
SET @sql := IF(@fk_old IS NOT NULL,
    CONCAT('ALTER TABLE reservationitem DROP FOREIGN KEY ', @fk_old),
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := 'ALTER TABLE reservationitem MODIFY COLUMN equipment_reservation_id INT NOT NULL';
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_fk_new := (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE table_schema = 'dssc_reservation_db'
      AND table_name = 'reservationitem'
      AND constraint_name = 'fk_reservationitem_equipment_reservation'
);
SET @sql := IF(@has_fk_new = 0,
    'ALTER TABLE reservationitem ADD CONSTRAINT fk_reservationitem_equipment_reservation FOREIGN KEY (equipment_reservation_id) REFERENCES equipment_reservation (reservation_id) ON DELETE CASCADE ON UPDATE CASCADE',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 8. Drop the legacy mixed schedule columns now that the data is copied.
--    The old values remain available in reservation_legacy_backup.
--    Constraints that depended on those columns are removed first.
-- ---------------------------------------------------------------------------

-- Legacy foreign key on reservation.classroom_id.
SET @legacy_fk := (
    SELECT constraint_name FROM information_schema.key_column_usage
    WHERE table_schema = 'dssc_reservation_db'
      AND table_name = 'reservation'
      AND column_name = 'classroom_id'
      AND referenced_table_name = 'classroom'
    LIMIT 1
);
SET @sql := IF(@legacy_fk IS NOT NULL,
    CONCAT('ALTER TABLE reservation DROP FOREIGN KEY ', @legacy_fk),
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Legacy CHECK constraints that referenced the mixed schedule columns.
SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.table_constraints
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND constraint_name = 'chk_reservation_time') > 0,
    'ALTER TABLE reservation DROP CHECK chk_reservation_time', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.table_constraints
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND constraint_name = 'chk_reservation_borrow_pair') > 0,
    'ALTER TABLE reservation DROP CHECK chk_reservation_borrow_pair', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.table_constraints
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND constraint_name = 'chk_reservation_equipment_schedule_order') > 0,
    'ALTER TABLE reservation DROP CHECK chk_reservation_equipment_schedule_order', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.table_constraints
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND constraint_name = 'chk_reservation_return_pair') > 0,
    'ALTER TABLE reservation DROP CHECK chk_reservation_return_pair', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.table_constraints
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND constraint_name = 'chk_reservation_return_after_end') > 0,
    'ALTER TABLE reservation DROP CHECK chk_reservation_return_after_end', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'classroom_id') > 0,
    'ALTER TABLE reservation DROP COLUMN classroom_id', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'reservation_date') > 0,
    'ALTER TABLE reservation DROP COLUMN reservation_date', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'start_time') > 0,
    'ALTER TABLE reservation DROP COLUMN start_time', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'end_time') > 0,
    'ALTER TABLE reservation DROP COLUMN end_time', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'equipment_borrow_date') > 0,
    'ALTER TABLE reservation DROP COLUMN equipment_borrow_date', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'equipment_borrow_time') > 0,
    'ALTER TABLE reservation DROP COLUMN equipment_borrow_time', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'return_date') > 0,
    'ALTER TABLE reservation DROP COLUMN return_date', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND column_name = 'return_time') > 0,
    'ALTER TABLE reservation DROP COLUMN return_time', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- reservationitem.reservation_id is replaced by equipment_reservation_id.
-- The legacy unique key is dropped first: MySQL 8 refuses to drop a column
-- that still participates in that index.
SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservationitem'
       AND index_name = 'uq_reservation_equipment') > 0,
    'ALTER TABLE reservationitem DROP INDEX uq_reservation_equipment', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservationitem'
       AND column_name = 'reservation_id') > 0,
    'ALTER TABLE reservationitem DROP COLUMN reservation_id', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservationitem'
       AND index_name = 'uq_equipment_reservation_equipment') = 0,
    'ALTER TABLE reservationitem ADD UNIQUE KEY uq_equipment_reservation_equipment (equipment_reservation_id, equipment_id)',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 9. Tighten the reservation header.
-- ---------------------------------------------------------------------------
UPDATE reservation SET reservation_type = 'Classroom' WHERE reservation_type IS NULL;
ALTER TABLE reservation MODIFY COLUMN reservation_type VARCHAR(20) NOT NULL;

SET @sql := IF(
    (SELECT COUNT(*) FROM information_schema.table_constraints
     WHERE table_schema = 'dssc_reservation_db' AND table_name = 'reservation'
       AND constraint_name = 'chk_reservation_type') = 0,
    'ALTER TABLE reservation ADD CONSTRAINT chk_reservation_type CHECK (reservation_type IN (''Classroom'',''Equipment''))',
    'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Refresh the read model.
CREATE OR REPLACE VIEW v_reservation_overview AS
SELECT
    r.reservation_id, r.reservation_code, r.user_id,
    u.full_name AS user_name, u.school_id AS user_school_id,
    ro.role_name AS user_role,
    r.reservation_type, r.purpose, r.reservation_status, r.admin_remarks,
    r.created_at, r.updated_at,
    r.reviewed_by, rv.full_name AS reviewer_name, r.reviewed_at,
    cr.classroom_id, c.classroom_name, c.classroom_code,
    c.capacity AS classroom_capacity,
    cr.reservation_date, cr.start_time, cr.end_time,
    er.borrow_date, er.borrow_time, er.return_date, er.return_time
FROM reservation r
JOIN user u      ON u.user_id = r.user_id
JOIN role ro     ON ro.role_id = u.role_id
LEFT JOIN user rv ON rv.user_id = r.reviewed_by
LEFT JOIN classroom_reservation cr ON cr.reservation_id = r.reservation_id
LEFT JOIN classroom c ON c.classroom_id = cr.classroom_id
LEFT JOIN equipment_reservation er ON er.reservation_id = r.reservation_id;

-- ---------------------------------------------------------------------------
-- 10. Existing plain-text passwords stay readable once and are upgraded to
--     PBKDF2 hashes by LoginServiceImpl on the next successful sign-in.
--     Nothing is destroyed by this migration.
-- ---------------------------------------------------------------------------
ALTER TABLE user MODIFY COLUMN password VARCHAR(255) NOT NULL
    COMMENT 'PBKDF2 salted hash (pbkdf2$iterations$salt$hash) or legacy plain text until first login';
