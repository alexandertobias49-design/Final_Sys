CREATE DATABASE  IF NOT EXISTS `dssc_reservation_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `dssc_reservation_db`;
-- MySQL dump 10.13  Distrib 8.0.45, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: dssc_reservation_db
-- ------------------------------------------------------
-- Server version	8.0.45

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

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
  `classroom_id` int DEFAULT NULL,
  `reservation_date` date NOT NULL,
  `start_time` time NOT NULL,
  `end_time` time NOT NULL,
  `equipment_borrow_date` date DEFAULT NULL,
  `equipment_borrow_time` time DEFAULT NULL,
  `return_date` date DEFAULT NULL,
  `return_time` time DEFAULT NULL,
  `purpose` varchar(120) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'Pending',
  `admin_remarks` text,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `reviewed_by` int DEFAULT NULL,
  `reviewed_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`reservation_id`),
  UNIQUE KEY `reservation_code` (`reservation_code`),
  KEY `idx_reservation_user` (`user_id`),
  KEY `idx_reservation_classroom_date` (`classroom_id`,`reservation_date`),
  KEY `idx_reservation_status` (`status`),
  KEY `fk_reservation_reviewer` (`reviewed_by`),
  CONSTRAINT `fk_reservation_classroom` FOREIGN KEY (`classroom_id`) REFERENCES `classroom` (`classroom_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_reservation_reviewer` FOREIGN KEY (`reviewed_by`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_reservation_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_reservation_borrow_pair` CHECK ((((`equipment_borrow_date` is null) and (`equipment_borrow_time` is null)) or ((`equipment_borrow_date` is not null) and (`equipment_borrow_time` is not null)))),
  CONSTRAINT `chk_reservation_equipment_schedule_order` CHECK ((((`equipment_borrow_date` is null) and (`equipment_borrow_time` is null) and (`return_date` is null) and (`return_time` is null)) or ((`equipment_borrow_date` is not null) and (`equipment_borrow_time` is not null) and (`return_date` is not null) and (`return_time` is not null) and (timestamp(`equipment_borrow_date`,`equipment_borrow_time`) <= timestamp(`reservation_date`,`start_time`)) and (timestamp(`return_date`,`return_time`) >= timestamp(`reservation_date`,`end_time`)) and (timestamp(`equipment_borrow_date`,`equipment_borrow_time`) < timestamp(`return_date`,`return_time`))))),
  CONSTRAINT `chk_reservation_purpose_not_blank` CHECK ((char_length(trim(`purpose`)) > 0)),
  CONSTRAINT `chk_reservation_return_after_end` CHECK (((`return_date` is null) or (`return_date` > `reservation_date`) or ((`return_date` = `reservation_date`) and (`return_time` >= `end_time`)))),
  CONSTRAINT `chk_reservation_return_pair` CHECK ((((`return_date` is null) and (`return_time` is null)) or ((`return_date` is not null) and (`return_time` is not null)))),
  CONSTRAINT `chk_reservation_status` CHECK ((`status` in (_utf8mb4'Pending',_utf8mb4'Approved',_utf8mb4'Rejected',_utf8mb4'Cancelled'))),
  CONSTRAINT `chk_reservation_time` CHECK ((`end_time` > `start_time`))
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reservation`
--

LOCK TABLES `reservation` WRITE;
/*!40000 ALTER TABLE `reservation` DISABLE KEYS */;
INSERT INTO `reservation` VALUES (1,'RES-3CAB58CF',6,6,'2026-12-12','08:00:00','22:00:00','2026-12-12','08:00:00','2026-12-12','22:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-28 16:50:19','2026-11-30 02:56:16',NULL,NULL),(3,'RES-TEST-USER5-001',5,1,'2026-12-05','08:00:00','10:00:00',NULL,NULL,NULL,NULL,'Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 02:39:00','2026-11-30 02:15:05',NULL,NULL),(4,'RES-TEST-USER6-001',6,1,'2026-12-05','08:00:00','10:00:00','2026-12-05','08:00:00','2026-12-05','10:00:00','Legacy reservation - purpose not recorded','Approved',NULL,'2026-11-29 02:51:37','2026-11-30 02:56:16',4,'2026-11-29 02:51:37'),(5,'RES-FC1A4554',5,NULL,'2026-12-05','08:00:00','10:00:00','2026-12-05','08:00:00','2026-12-05','10:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 03:32:54','2026-11-30 02:56:16',NULL,NULL),(6,'RES-543863B5',5,6,'2026-12-01','00:00:00','23:59:00',NULL,NULL,NULL,NULL,'Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 08:36:41','2026-11-30 02:15:05',NULL,NULL),(7,'RES-28D7FD16',5,NULL,'2026-12-09','03:00:00','18:00:00','2026-12-09','03:00:00','2026-12-09','18:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:07:19','2026-11-30 02:56:16',NULL,NULL),(8,'RES-81528857',5,6,'2026-12-05','02:00:00','07:00:00',NULL,NULL,NULL,NULL,'Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:13:04','2026-11-30 02:15:05',NULL,NULL),(9,'RES-216E0477',5,NULL,'2026-12-02','06:00:00','21:00:00','2026-12-02','06:00:00','2026-12-02','21:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:34:14','2026-11-30 02:56:16',NULL,NULL),(10,'RES-1F1B1BDA',5,NULL,'2026-12-05','13:00:00','17:00:00','2026-12-05','13:00:00','2026-12-05','17:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:38:50','2026-11-30 02:56:16',NULL,NULL),(11,'RES-6FE0EA39',5,NULL,'2026-12-05','13:00:00','17:00:00','2026-12-05','13:00:00','2026-12-05','17:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:39:06','2026-11-30 02:56:16',NULL,NULL),(12,'RES-7FBB09EE',5,NULL,'2026-12-15','00:00:00','04:00:00','2026-12-15','00:00:00','2026-12-15','04:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:48:46','2026-11-30 02:56:16',NULL,NULL),(13,'RES-55E0784E',5,NULL,'2026-12-10','01:00:00','05:00:00','2026-12-10','01:00:00','2026-12-10','05:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:55:19','2026-11-30 02:56:16',NULL,NULL),(14,'RES-5E135648',5,NULL,'2026-12-10','01:00:00','05:00:00','2026-12-10','01:00:00','2026-12-10','05:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:55:21','2026-11-30 02:56:16',NULL,NULL),(15,'RES-11E30EC4',5,3,'2026-11-30','17:00:00','20:00:00',NULL,NULL,NULL,NULL,'Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 09:57:19','2026-11-30 02:15:05',NULL,NULL),(16,'RES-0E3810C8',5,6,'2026-12-26','00:00:00','18:00:00',NULL,NULL,NULL,NULL,'Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 10:05:24','2026-11-30 02:15:05',NULL,NULL),(17,'RES-B0CDD962',5,2,'2026-12-12','00:00:00','10:00:00',NULL,NULL,NULL,NULL,'Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 10:05:46','2026-11-30 02:15:05',NULL,NULL),(18,'RES-ABAA6419',6,NULL,'2026-12-10','07:00:00','10:00:00','2026-12-10','07:00:00','2026-12-10','10:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 10:21:31','2026-11-30 02:56:16',NULL,NULL),(19,'RES-E5F3EDF8',5,6,'2026-12-30','00:00:00','05:00:00',NULL,NULL,NULL,NULL,'Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 11:44:34','2026-11-30 02:15:05',NULL,NULL),(20,'RES-E62CD54E',5,NULL,'2026-12-12','01:00:00','02:00:00','2026-12-12','01:00:00','2026-12-12','02:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 13:15:21','2026-11-30 02:56:16',NULL,NULL),(21,'RES-54E2F7C0',5,NULL,'2026-12-05','02:00:00','05:00:00','2026-12-05','02:00:00','2026-12-05','05:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 18:04:54','2026-11-30 02:56:16',NULL,NULL),(22,'RES-AE49F932',5,NULL,'2026-12-11','01:00:00','06:00:00','2026-12-11','01:00:00','2026-12-11','06:00:00','Legacy reservation - purpose not recorded','Pending',NULL,'2026-11-29 18:14:31','2026-11-30 02:56:16',NULL,NULL),(23,'RES-B63F86EC',5,NULL,'2026-11-30','23:00:00','23:59:00','2026-11-30','23:00:00','2026-11-30','23:59:00','For thesis','Pending',NULL,'2026-11-30 02:28:28','2026-11-30 02:56:16',NULL,NULL);
/*!40000 ALTER TABLE `reservation` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-30 11:05:04
