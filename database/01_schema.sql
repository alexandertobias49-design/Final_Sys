-- ============================================================================
-- DSSC Classroom and Equipment Reservation System
-- Full normalized MySQL 8.0 schema (1NF / 2NF / 3NF)
-- Database: dssc_reservation_db
--
-- Relationship overview
--   role             1 --- N user
--   building         1 --- N classroom
--   classroomcategory 1 -- N classroom
--   equipmentcategory 1 - N equipment
--   user             1 --- N reservation
--   reservation      1 --- 1 classroom_reservation   (classroom workflow)
--   reservation      1 --- 1 equipment_reservation   (equipment workflow)
--   equipment_reservation 1 --- N reservationitem
--   equipment        1 --- N reservationitem
--
-- Every reservation row stores only data that is TRUE FOR BOTH workflows.
-- Classroom scheduling lives in classroom_reservation.
-- Equipment borrowing scheduling lives in equipment_reservation.
-- This removes the partial / transitive dependencies of the legacy flat
-- "reservation" table (which mixed both workflows in one row).
--
-- Run this file on a fresh database. For an existing legacy database use
-- 02_migrate_from_legacy.sql instead, which preserves all old records.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS dssc_reservation_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE dssc_reservation_db;

-- ---------------------------------------------------------------------------
-- Lookup tables (3NF: descriptive lookup data is not repeated per record)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS role (
    role_id   INT          NOT NULL,
    role_name VARCHAR(50)  NOT NULL,
    PRIMARY KEY (role_id),
    UNIQUE KEY uq_role_name (role_name)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS building (
    building_id   INT          NOT NULL AUTO_INCREMENT,
    building_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (building_id),
    UNIQUE KEY uq_building_name (building_name)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS classroomcategory (
    category_id   INT          NOT NULL AUTO_INCREMENT,
    category_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (category_id),
    UNIQUE KEY uq_classroomcategory_name (category_name)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS equipmentcategory (
    category_id   INT          NOT NULL AUTO_INCREMENT,
    category_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (category_id),
    UNIQUE KEY uq_equipmentcategory_name (category_name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Accounts. Passwords are salted PBKDF2 hashes produced by PasswordUtil:
--   pbkdf2$<iterations>$<base64 salt>$<base64 hash>
-- The legacy plain-text values are accepted once and upgraded on login.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user (
    user_id    INT          NOT NULL AUTO_INCREMENT,
    full_name  VARCHAR(255) NOT NULL,
    school_id  VARCHAR(255) NOT NULL,
    email      VARCHAR(255) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    role_id    INT          NOT NULL,
    account_status VARCHAR(20) NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_user_school_id (school_id),
    UNIQUE KEY uq_user_email (email),
    KEY idx_user_role (role_id),
    KEY idx_user_status (account_status),
    CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES role (role_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_user_status CHECK (account_status IN ('Active', 'Inactive'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Inventory
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS classroom (
    classroom_id   INT          NOT NULL AUTO_INCREMENT,
    classroom_code VARCHAR(50)  NOT NULL,
    classroom_name VARCHAR(100) NOT NULL,
    category_id    INT          NOT NULL,
    building_id    INT          NOT NULL,
    capacity       INT          NOT NULL,
    description    TEXT         NULL,
    image_path     VARCHAR(255) NULL,
    classroom_status VARCHAR(20) NOT NULL DEFAULT 'Active',
    created_at     TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (classroom_id),
    UNIQUE KEY uq_classroom_code (classroom_code),
    KEY idx_classroom_category (category_id),
    KEY idx_classroom_building (building_id),
    KEY idx_classroom_status (classroom_status),
    CONSTRAINT fk_classroom_building FOREIGN KEY (building_id) REFERENCES building (building_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_classroom_category FOREIGN KEY (category_id) REFERENCES classroomcategory (category_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_classroom_capacity CHECK (capacity > 0),
    CONSTRAINT chk_classroom_status CHECK (classroom_status IN ('Active', 'Inactive'))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS equipment (
    equipment_id   INT          NOT NULL AUTO_INCREMENT,
    equipment_code VARCHAR(50)  NOT NULL,
    equipment_name VARCHAR(100) NOT NULL,
    category_id    INT          NOT NULL,
    description    TEXT         NULL,
    image_path     VARCHAR(255) NULL,
    total_quantity INT          NOT NULL DEFAULT 0,
    equipment_status VARCHAR(20) NOT NULL DEFAULT 'Active',
    created_at     TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (equipment_id),
    UNIQUE KEY uq_equipment_code (equipment_code),
    KEY idx_equipment_category (category_id),
    KEY idx_equipment_status (equipment_status),
    CONSTRAINT fk_equipment_category FOREIGN KEY (category_id) REFERENCES equipmentcategory (category_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_equipment_quantity CHECK (total_quantity >= 0),
    CONSTRAINT chk_equipment_status CHECK (equipment_status IN ('Active', 'Inactive'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Reservation header: only fields shared by both workflows.
-- reservation_type is a discriminator; exactly one matching child row must
-- exist. The database only checks that reservation_type is 'Classroom' or
-- 'Equipment'. The one-child rule is enforced by the DAO transaction, which
-- inserts the header and its child row together; there is no
-- fk_reservation_type constraint.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reservation (
    reservation_id   INT          NOT NULL AUTO_INCREMENT,
    reservation_code VARCHAR(50)  NOT NULL,
    user_id          INT          NOT NULL,
    reservation_type VARCHAR(20)  NOT NULL,
    purpose          VARCHAR(120) NOT NULL,
    reservation_status VARCHAR(20) NOT NULL DEFAULT 'Pending',
    admin_remarks    TEXT         NULL,
    created_at       TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    reviewed_by      INT          NULL,
    reviewed_at      TIMESTAMP    NULL DEFAULT NULL,
    PRIMARY KEY (reservation_id),
    UNIQUE KEY uq_reservation_code (reservation_code),
    KEY idx_reservation_user (user_id),
    KEY idx_reservation_status (reservation_status),
    KEY idx_reservation_type_status (reservation_type, reservation_status),
    KEY idx_reservation_reviewer (reviewed_by),
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES user (user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_reservation_reviewer FOREIGN KEY (reviewed_by) REFERENCES user (user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_reservation_type CHECK (reservation_type IN ('Classroom', 'Equipment')),
    CONSTRAINT chk_reservation_status CHECK (reservation_status IN ('Pending', 'Approved', 'Rejected', 'Cancelled')),
    CONSTRAINT chk_reservation_purpose CHECK (CHAR_LENGTH(TRIM(purpose)) > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Classroom workflow details (1:1 with reservation).
-- The primary key doubles as the foreign key, which is what makes this a
-- true one-to-one child table.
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

-- ---------------------------------------------------------------------------
-- Equipment workflow details (1:1 with reservation).
-- ---------------------------------------------------------------------------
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
-- Requested equipment (1NF: one row per equipment item, never a CSV column).
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reservationitem (
    reservation_item_id     INT NOT NULL AUTO_INCREMENT,
    equipment_reservation_id INT NOT NULL,
    equipment_id            INT NOT NULL,
    quantity                INT NOT NULL,
    PRIMARY KEY (reservation_item_id),
    UNIQUE KEY uq_equipment_reservation_equipment (equipment_reservation_id, equipment_id),
    KEY idx_reservationitem_equipment (equipment_id),
    CONSTRAINT fk_reservationitem_equipment_reservation FOREIGN KEY (equipment_reservation_id)
        REFERENCES equipment_reservation (reservation_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_reservationitem_equipment FOREIGN KEY (equipment_id)
        REFERENCES equipment (equipment_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_reservationitem_quantity CHECK (quantity > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------------
-- Read model used by the student history and the admin reservation screens.
-- A LEFT JOIN keeps classroom-only and equipment-only rows complete.
-- ---------------------------------------------------------------------------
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
