-- MySQL dump 10.13  Distrib 8.0.45, for Linux (x86_64)
--
-- Host: 127.0.0.1    Database: dssc_reservation_db
-- ------------------------------------------------------
-- Server version	8.0.45

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `dssc_reservation_db`
--

/*!40000 DROP DATABASE IF EXISTS `dssc_reservation_db`*/;

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `dssc_reservation_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `dssc_reservation_db`;

--
-- Table structure for table `building`
--

DROP TABLE IF EXISTS `building`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `building` (
  `building_id` int NOT NULL AUTO_INCREMENT,
  `building_name` varchar(100) NOT NULL,
  PRIMARY KEY (`building_id`),
  UNIQUE KEY `uq_building_name` (`building_name`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `building`
--

LOCK TABLES `building` WRITE;
/*!40000 ALTER TABLE `building` DISABLE KEYS */;
INSERT INTO `building` VALUES (2,'Academic Building'),(3,'Laboratory Building'),(1,'Main Building');
/*!40000 ALTER TABLE `building` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `classroom`
--

DROP TABLE IF EXISTS `classroom`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `classroom` (
  `classroom_id` int NOT NULL AUTO_INCREMENT,
  `classroom_code` varchar(50) NOT NULL,
  `classroom_name` varchar(100) NOT NULL,
  `category_id` int NOT NULL,
  `building_id` int NOT NULL,
  `capacity` int NOT NULL,
  `description` text,
  `image_path` varchar(255) DEFAULT NULL,
  `classroom_status` varchar(20) NOT NULL DEFAULT 'Active',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`classroom_id`),
  UNIQUE KEY `uq_classroom_code` (`classroom_code`),
  KEY `idx_classroom_category` (`category_id`),
  KEY `idx_classroom_building` (`building_id`),
  KEY `idx_classroom_status` (`classroom_status`),
  CONSTRAINT `fk_classroom_building` FOREIGN KEY (`building_id`) REFERENCES `building` (`building_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_classroom_category` FOREIGN KEY (`category_id`) REFERENCES `classroomcategory` (`category_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_classroom_capacity` CHECK ((`capacity` > 0)),
  CONSTRAINT `chk_classroom_status` CHECK ((`classroom_status` in (_utf8mb4'Active',_utf8mb4'Inactive')))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `classroom`
--

LOCK TABLES `classroom` WRITE;
/*!40000 ALTER TABLE `classroom` DISABLE KEYS */;
INSERT INTO `classroom` VALUES (1,'CR-204','Lecture Room 204',3,2,40,'Lecture room for classroom discussions and academic activities.',NULL,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(2,'CR-110','Modular Room 110',2,1,30,'Modular classroom for flexible learning activities.',NULL,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(3,'CR-LAB1','Computer Laboratory 1',1,3,35,'Computer laboratory for computer-based learning.',NULL,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(4,'CR-305','Lecture Room 305',3,2,45,'Lecture room for academic instruction.',NULL,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(5,'CR-118','Modular Room 118',2,1,30,'Modular classroom for flexible classroom activities.',NULL,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(6,'CR-AVR','Audio Visual Room',5,2,60,'Room equipped for audio visual presentations.',NULL,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15');
/*!40000 ALTER TABLE `classroom` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `classroom_reservation`
--

DROP TABLE IF EXISTS `classroom_reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `classroom_reservation` (
  `reservation_id` int NOT NULL,
  `classroom_id` int NOT NULL,
  `reservation_date` date NOT NULL,
  `start_time` time NOT NULL,
  `end_time` time NOT NULL,
  PRIMARY KEY (`reservation_id`),
  KEY `idx_classroom_reservation_slot` (`classroom_id`,`reservation_date`,`start_time`),
  CONSTRAINT `fk_classroom_reservation_classroom` FOREIGN KEY (`classroom_id`) REFERENCES `classroom` (`classroom_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_classroom_reservation_header` FOREIGN KEY (`reservation_id`) REFERENCES `reservation` (`reservation_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_classroom_reservation_time` CHECK ((`end_time` > `start_time`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `classroom_reservation`
--

LOCK TABLES `classroom_reservation` WRITE;
/*!40000 ALTER TABLE `classroom_reservation` DISABLE KEYS */;
/*!40000 ALTER TABLE `classroom_reservation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `classroomcategory`
--

DROP TABLE IF EXISTS `classroomcategory`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `classroomcategory` (
  `category_id` int NOT NULL AUTO_INCREMENT,
  `category_name` varchar(100) NOT NULL,
  PRIMARY KEY (`category_id`),
  UNIQUE KEY `uq_classroomcategory_name` (`category_name`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `classroomcategory`
--

LOCK TABLES `classroomcategory` WRITE;
/*!40000 ALTER TABLE `classroomcategory` DISABLE KEYS */;
INSERT INTO `classroomcategory` VALUES (5,'Audio Visual Room'),(1,'Computer Laboratory'),(3,'Lecture Room'),(2,'Modular'),(4,'Science Laboratory');
/*!40000 ALTER TABLE `classroomcategory` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `equipment`
--

DROP TABLE IF EXISTS `equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipment` (
  `equipment_id` int NOT NULL AUTO_INCREMENT,
  `equipment_code` varchar(50) NOT NULL,
  `equipment_name` varchar(100) NOT NULL,
  `category_id` int NOT NULL,
  `description` text,
  `image_path` varchar(255) DEFAULT NULL,
  `total_quantity` int NOT NULL DEFAULT '0',
  `equipment_status` varchar(20) NOT NULL DEFAULT 'Active',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`equipment_id`),
  UNIQUE KEY `uq_equipment_code` (`equipment_code`),
  KEY `idx_equipment_category` (`category_id`),
  KEY `idx_equipment_status` (`equipment_status`),
  CONSTRAINT `fk_equipment_category` FOREIGN KEY (`category_id`) REFERENCES `equipmentcategory` (`category_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_equipment_quantity` CHECK ((`total_quantity` >= 0)),
  CONSTRAINT `chk_equipment_status` CHECK ((`equipment_status` in (_utf8mb4'Active',_utf8mb4'Inactive')))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `equipment`
--

LOCK TABLES `equipment` WRITE;
/*!40000 ALTER TABLE `equipment` DISABLE KEYS */;
INSERT INTO `equipment` VALUES (1,'EQ-001','Projector',3,'HD 3600 lumens, HDMI/VGA',NULL,8,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(2,'EQ-002','Laptop',1,'Core i5, 8GB RAM',NULL,12,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(3,'EQ-003','Speaker',2,'Portable Bluetooth speaker',NULL,6,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(4,'EQ-004','Microphone',2,'Wireless handheld microphone',NULL,10,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(5,'EQ-005','TV Monitor',3,'55-inch 4K display',NULL,4,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15'),(6,'EQ-006','Document Camera',3,'Visual presenter, 1080p',NULL,3,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15');
/*!40000 ALTER TABLE `equipment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `equipment_reservation`
--

DROP TABLE IF EXISTS `equipment_reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipment_reservation` (
  `reservation_id` int NOT NULL,
  `borrow_date` date NOT NULL,
  `borrow_time` time NOT NULL,
  `return_date` date NOT NULL,
  `return_time` time NOT NULL,
  PRIMARY KEY (`reservation_id`),
  KEY `idx_equipment_reservation_period` (`borrow_date`,`borrow_time`,`return_date`,`return_time`),
  CONSTRAINT `fk_equipment_reservation_header` FOREIGN KEY (`reservation_id`) REFERENCES `reservation` (`reservation_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_equipment_reservation_period` CHECK ((timestamp(`return_date`,`return_time`) > timestamp(`borrow_date`,`borrow_time`)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `equipment_reservation`
--

LOCK TABLES `equipment_reservation` WRITE;
/*!40000 ALTER TABLE `equipment_reservation` DISABLE KEYS */;
/*!40000 ALTER TABLE `equipment_reservation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `equipmentcategory`
--

DROP TABLE IF EXISTS `equipmentcategory`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipmentcategory` (
  `category_id` int NOT NULL AUTO_INCREMENT,
  `category_name` varchar(100) NOT NULL,
  PRIMARY KEY (`category_id`),
  UNIQUE KEY `uq_equipmentcategory_name` (`category_name`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `equipmentcategory`
--

LOCK TABLES `equipmentcategory` WRITE;
/*!40000 ALTER TABLE `equipmentcategory` DISABLE KEYS */;
INSERT INTO `equipmentcategory` VALUES (2,'Audio Equipment'),(1,'Computer Equipment'),(4,'Laboratory Equipment'),(5,'Office Equipment'),(3,'Presentation Equipment');
/*!40000 ALTER TABLE `equipmentcategory` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reservation`
--

DROP TABLE IF EXISTS `reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reservation` (
  `reservation_id` int NOT NULL AUTO_INCREMENT,
  `reservation_code` varchar(50) NOT NULL,
  `user_id` int NOT NULL,
  `reservation_type` varchar(20) NOT NULL,
  `purpose` varchar(120) NOT NULL,
  `reservation_status` varchar(20) NOT NULL DEFAULT 'Pending',
  `admin_remarks` text,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `reviewed_by` int DEFAULT NULL,
  `reviewed_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`reservation_id`),
  UNIQUE KEY `uq_reservation_code` (`reservation_code`),
  KEY `idx_reservation_user` (`user_id`),
  KEY `idx_reservation_status` (`reservation_status`),
  KEY `idx_reservation_type_status` (`reservation_type`,`reservation_status`),
  KEY `idx_reservation_reviewer` (`reviewed_by`),
  CONSTRAINT `fk_reservation_reviewer` FOREIGN KEY (`reviewed_by`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_reservation_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_reservation_purpose` CHECK ((char_length(trim(`purpose`)) > 0)),
  CONSTRAINT `chk_reservation_status` CHECK ((`reservation_status` in (_utf8mb4'Pending',_utf8mb4'Approved',_utf8mb4'Rejected',_utf8mb4'Cancelled'))),
  CONSTRAINT `chk_reservation_type` CHECK ((`reservation_type` in (_utf8mb4'Classroom',_utf8mb4'Equipment')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reservation`
--

LOCK TABLES `reservation` WRITE;
/*!40000 ALTER TABLE `reservation` DISABLE KEYS */;
/*!40000 ALTER TABLE `reservation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reservationitem`
--

DROP TABLE IF EXISTS `reservationitem`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reservationitem` (
  `reservation_item_id` int NOT NULL AUTO_INCREMENT,
  `equipment_reservation_id` int NOT NULL,
  `equipment_id` int NOT NULL,
  `quantity` int NOT NULL,
  PRIMARY KEY (`reservation_item_id`),
  UNIQUE KEY `uq_equipment_reservation_equipment` (`equipment_reservation_id`,`equipment_id`),
  KEY `idx_reservationitem_equipment` (`equipment_id`),
  CONSTRAINT `fk_reservationitem_equipment` FOREIGN KEY (`equipment_id`) REFERENCES `equipment` (`equipment_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_reservationitem_equipment_reservation` FOREIGN KEY (`equipment_reservation_id`) REFERENCES `equipment_reservation` (`reservation_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_reservationitem_quantity` CHECK ((`quantity` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reservationitem`
--

LOCK TABLES `reservationitem` WRITE;
/*!40000 ALTER TABLE `reservationitem` DISABLE KEYS */;
/*!40000 ALTER TABLE `reservationitem` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `role`
--

DROP TABLE IF EXISTS `role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `role` (
  `role_id` int NOT NULL,
  `role_name` varchar(50) NOT NULL,
  PRIMARY KEY (`role_id`),
  UNIQUE KEY `uq_role_name` (`role_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `role`
--

LOCK TABLES `role` WRITE;
/*!40000 ALTER TABLE `role` DISABLE KEYS */;
INSERT INTO `role` VALUES (3,'Admin'),(2,'Faculty'),(1,'Student');
/*!40000 ALTER TABLE `role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user`
--

DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user` (
  `user_id` int NOT NULL AUTO_INCREMENT,
  `full_name` varchar(255) NOT NULL,
  `school_id` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `role_id` int NOT NULL,
  `account_status` varchar(20) NOT NULL DEFAULT 'Active',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uq_user_school_id` (`school_id`),
  UNIQUE KEY `uq_user_email` (`email`),
  KEY `idx_user_role` (`role_id`),
  KEY `idx_user_status` (`account_status`),
  CONSTRAINT `fk_user_role` FOREIGN KEY (`role_id`) REFERENCES `role` (`role_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_user_status` CHECK ((`account_status` in (_utf8mb4'Active',_utf8mb4'Inactive')))
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user`
--

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` VALUES (1,'DSSC Administrator','ADMIN-001','admin@dssc.edu.ph','pbkdf2$120000$8sC2qKkt1lJrV4j/elrFvw==$iwojmgWatA5Z44+QA6YXu/QSiEdrUxhz7WS/MgzYd3c=',3,'Active','2026-11-30 11:39:15','2026-11-30 11:39:15');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Temporary view structure for view `v_reservation_overview`
--

DROP TABLE IF EXISTS `v_reservation_overview`;
/*!50001 DROP VIEW IF EXISTS `v_reservation_overview`*/;
SET @saved_cs_client     = @@character_set_client;
/*!50503 SET character_set_client = utf8mb4 */;
/*!50001 CREATE VIEW `v_reservation_overview` AS SELECT 
 1 AS `reservation_id`,
 1 AS `reservation_code`,
 1 AS `user_id`,
 1 AS `user_name`,
 1 AS `user_school_id`,
 1 AS `user_role`,
 1 AS `reservation_type`,
 1 AS `purpose`,
 1 AS `reservation_status`,
 1 AS `admin_remarks`,
 1 AS `created_at`,
 1 AS `updated_at`,
 1 AS `reviewed_by`,
 1 AS `reviewer_name`,
 1 AS `reviewed_at`,
 1 AS `classroom_id`,
 1 AS `classroom_name`,
 1 AS `classroom_code`,
 1 AS `classroom_capacity`,
 1 AS `reservation_date`,
 1 AS `start_time`,
 1 AS `end_time`,
 1 AS `borrow_date`,
 1 AS `borrow_time`,
 1 AS `return_date`,
 1 AS `return_time`*/;
SET character_set_client = @saved_cs_client;

--
-- Current Database: `dssc_reservation_db`
--

USE `dssc_reservation_db`;

--
-- Final view structure for view `v_reservation_overview`
--

/*!50001 DROP VIEW IF EXISTS `v_reservation_overview`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_0900_ai_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 DEFINER=`root`@`localhost` SQL SECURITY DEFINER */
/*!50001 VIEW `v_reservation_overview` AS select `r`.`reservation_id` AS `reservation_id`,`r`.`reservation_code` AS `reservation_code`,`r`.`user_id` AS `user_id`,`u`.`full_name` AS `user_name`,`u`.`school_id` AS `user_school_id`,`ro`.`role_name` AS `user_role`,`r`.`reservation_type` AS `reservation_type`,`r`.`purpose` AS `purpose`,`r`.`reservation_status` AS `reservation_status`,`r`.`admin_remarks` AS `admin_remarks`,`r`.`created_at` AS `created_at`,`r`.`updated_at` AS `updated_at`,`r`.`reviewed_by` AS `reviewed_by`,`rv`.`full_name` AS `reviewer_name`,`r`.`reviewed_at` AS `reviewed_at`,`cr`.`classroom_id` AS `classroom_id`,`c`.`classroom_name` AS `classroom_name`,`c`.`classroom_code` AS `classroom_code`,`c`.`capacity` AS `classroom_capacity`,`cr`.`reservation_date` AS `reservation_date`,`cr`.`start_time` AS `start_time`,`cr`.`end_time` AS `end_time`,`er`.`borrow_date` AS `borrow_date`,`er`.`borrow_time` AS `borrow_time`,`er`.`return_date` AS `return_date`,`er`.`return_time` AS `return_time` from ((((((`reservation` `r` join `user` `u` on((`u`.`user_id` = `r`.`user_id`))) join `role` `ro` on((`ro`.`role_id` = `u`.`role_id`))) left join `user` `rv` on((`rv`.`user_id` = `r`.`reviewed_by`))) left join `classroom_reservation` `cr` on((`cr`.`reservation_id` = `r`.`reservation_id`))) left join `classroom` `c` on((`c`.`classroom_id` = `cr`.`classroom_id`))) left join `equipment_reservation` `er` on((`er`.`reservation_id` = `r`.`reservation_id`))) */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-30 11:39:15
