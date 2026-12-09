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
  `status` varchar(20) NOT NULL DEFAULT 'Active',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`classroom_id`),
  UNIQUE KEY `classroom_code` (`classroom_code`),
  KEY `idx_classroom_category` (`category_id`),
  KEY `idx_classroom_building` (`building_id`),
  KEY `idx_classroom_status` (`status`),
  CONSTRAINT `fk_classroom_building` FOREIGN KEY (`building_id`) REFERENCES `building` (`building_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_classroom_category` FOREIGN KEY (`category_id`) REFERENCES `classroomcategory` (`category_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_classroom_capacity` CHECK ((`capacity` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `classroom`
--

LOCK TABLES `classroom` WRITE;
/*!40000 ALTER TABLE `classroom` DISABLE KEYS */;
INSERT INTO `classroom` VALUES (1,'CR-204','Lecture Room 204',3,2,40,'Lecture room for classroom discussions and academic activities.',NULL,'Active','2026-11-05 11:35:51','2026-11-05 11:35:51'),(2,'CR-110','Modular Room 110',2,1,30,'Modular classroom for flexible learning activities.',NULL,'Active','2026-11-05 11:35:51','2026-11-05 11:35:51'),(3,'CR-LAB1','Computer Laboratory 1',1,3,35,'Computer laboratory for computer-based learning.',NULL,'Active','2026-11-05 11:35:51','2026-11-05 11:35:51'),(4,'CR-305','Lecture Room 305',3,2,45,'Lecture room for academic instruction.',NULL,'Active','2026-11-05 11:35:51','2026-11-05 11:35:51'),(5,'CR-118','Modular Room 118',2,1,30,'Modular classroom for flexible classroom activities.',NULL,'Active','2026-11-05 11:35:51','2026-11-05 11:35:51'),(6,'CR-AVR','Audio Visual Room',5,2,60,'Room equipped for audio visual presentations.',NULL,'Active','2026-11-05 11:35:51','2026-11-05 11:35:51');
/*!40000 ALTER TABLE `classroom` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-30 11:05:05
