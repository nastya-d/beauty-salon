-- MySQL dump 10.13  Distrib 8.0.19, for Win64 (x86_64)
--
-- Host: localhost    Database: beauty_salon
-- ------------------------------------------------------
-- Server version	8.0.46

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
-- Table structure for table `appointments`
--

DROP TABLE IF EXISTS `appointments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `appointments` (
                                `id` bigint NOT NULL AUTO_INCREMENT,
                                `client_id` bigint NOT NULL,
                                `master_id` bigint NOT NULL,
                                `service_id` bigint NOT NULL,
                                `appt_datetime` datetime NOT NULL,
                                `status` enum('booked','completed','cancelled') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'booked',
                                `price_fact` decimal(10,2) NOT NULL,
                                `cancel_reason` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                                `salary_id` bigint DEFAULT NULL,
                                PRIMARY KEY (`id`),
                                KEY `client_id` (`client_id`),
                                KEY `master_id` (`master_id`),
                                KEY `service_id` (`service_id`),
                                KEY `fk_appt_salary` (`salary_id`),
                                CONSTRAINT `appointments_ibfk_1` FOREIGN KEY (`client_id`) REFERENCES `clients` (`id`),
                                CONSTRAINT `appointments_ibfk_2` FOREIGN KEY (`master_id`) REFERENCES `masters` (`id`),
                                CONSTRAINT `appointments_ibfk_3` FOREIGN KEY (`service_id`) REFERENCES `services` (`id`),
                                CONSTRAINT `fk_appt_salary` FOREIGN KEY (`salary_id`) REFERENCES `salaries` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=30 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `appointments`
--

LOCK TABLES `appointments` WRITE;
/*!40000 ALTER TABLE `appointments` DISABLE KEYS */;
INSERT INTO `appointments` VALUES (1,1,1,1,'2026-09-05 10:00:00','completed',1500.00,NULL,1),(2,2,2,3,'2026-09-05 14:00:00','completed',1800.00,NULL,2),(3,3,1,2,'2026-09-08 11:00:00','completed',3500.00,NULL,1),(4,4,3,5,'2026-09-10 12:00:00','completed',2500.00,NULL,3),(5,5,2,4,'2026-09-12 15:00:00','completed',2200.00,NULL,2),(6,6,1,1,'2026-09-15 10:00:00','completed',1500.00,NULL,1),(7,2,3,6,'2026-09-18 13:00:00','completed',2000.00,NULL,3),(8,4,1,2,'2026-09-20 16:00:00','cancelled',3500.00,'Клиент не пришёл',NULL),(9,1,2,3,'2026-10-05 10:00:00','completed',1800.00,NULL,6),(10,3,1,1,'2026-10-06 12:00:00','completed',1500.00,NULL,4),(11,1,1,1,'2026-10-23 13:35:00','completed',1500.00,NULL,4),(12,1,1,1,'2026-10-21 13:34:00','cancelled',1500.00,'Болезнь',NULL),(13,1,1,1,'2026-10-07 14:16:00','completed',1500.00,NULL,4),(14,3,3,5,'2026-10-07 14:27:00','completed',2500.00,NULL,5),(15,1,1,2,'2026-10-13 14:28:00','completed',3500.00,NULL,4),(16,1,3,5,'2026-10-17 14:30:00','completed',2500.00,NULL,5),(17,1,1,1,'2026-10-29 15:54:00','cancelled',1500.00,'Болезнь',NULL),(18,3,5,4,'2026-08-29 09:30:00','completed',2200.00,NULL,7),(19,1,1,1,'2026-10-29 12:30:00','completed',1500.00,NULL,9),(20,7,5,8,'2026-10-20 11:15:00','booked',1200.00,NULL,NULL),(21,1,1,3,'2026-10-13 19:34:00','completed',1800.00,NULL,9),(22,5,3,5,'2026-08-18 20:05:00','cancelled',2500.00,'Опоздание',NULL),(23,7,5,7,'2026-10-29 21:01:00','completed',2500.00,NULL,12),(24,7,5,8,'2026-10-10 19:22:00','cancelled',1200.00,'+79030658479,090090',NULL),(25,7,5,8,'6060-06-06 00:23:00','completed',1200.00,NULL,11),(26,3,5,4,'6060-06-06 05:59:00','completed',2200.00,NULL,11),(27,7,5,7,'2026-10-29 07:10:00','completed',2500.00,NULL,12),(28,7,5,7,'2026-10-28 07:10:00','completed',2500.00,NULL,13),(29,1,1,6,'2026-10-31 20:44:00','booked',2000.00,NULL,NULL);
/*!40000 ALTER TABLE `appointments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `clients`
--

DROP TABLE IF EXISTS `clients`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `clients` (
                           `id` bigint NOT NULL AUTO_INCREMENT,
                           `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                           `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
                           `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                           `birth_date` date DEFAULT NULL,
                           `notes` text COLLATE utf8mb4_unicode_ci,
                           `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           `is_active` tinyint(1) NOT NULL DEFAULT '1',
                           PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `clients`
--

LOCK TABLES `clients` WRITE;
/*!40000 ALTER TABLE `clients` DISABLE KEYS */;
INSERT INTO `clients` VALUES (1,'Соколова Дарья','+79444444444','dubininastenka@gmail.com',NULL,'Любит горячий шоколад','2026-10-14 15:41:27',1),(2,'Морозова Ирина','+79555555555',NULL,NULL,NULL,'2026-10-14 15:41:27',1),(3,'Волкова Ксения','+79666666666',NULL,NULL,NULL,'2026-10-14 15:41:27',1),(4,'Орлова Наталья','+79777777777',NULL,NULL,NULL,'2026-10-14 15:41:27',1),(5,'Зайцева Юлия','+79888888888',NULL,NULL,NULL,'2026-10-14 15:41:27',1),(6,'Белова Марина','+79999999999','bhbh@mail.ru','2020-12-12','Не ест сахар','2026-10-14 15:41:27',1),(7,'Анастасия Дубинина','89969342968','dubininastenka@gmail.com',NULL,NULL,'2026-10-15 14:39:33',0);
/*!40000 ALTER TABLE `clients` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `expenses`
--

DROP TABLE IF EXISTS `recurring_expenses`;
CREATE TABLE `recurring_expenses` (
                                      `id` bigint NOT NULL AUTO_INCREMENT,
                                      `category` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                                      `amount` decimal(10,2) NOT NULL,
                                      `day_of_month` int NOT NULL DEFAULT '1',
                                      `start_month` char(7) COLLATE utf8mb4_unicode_ci NOT NULL,
                                      `comment` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                                      `is_active` tinyint(1) NOT NULL DEFAULT '1',
                                      PRIMARY KEY (`id`),
                                      CONSTRAINT `recurring_chk_amount` CHECK ((`amount` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `expenses`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `expenses` (
                            `id` bigint NOT NULL AUTO_INCREMENT,
                            `category` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                            `amount` decimal(10,2) NOT NULL,
                            `exp_date` date NOT NULL,
                            `comment` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                            `recurring_id` bigint DEFAULT NULL,
                            `recurring_period` char(7) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                            PRIMARY KEY (`id`),
                            CONSTRAINT `expenses_chk_1` CHECK ((`amount` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `expenses`
--

LOCK TABLES `expenses` WRITE;
/*!40000 ALTER TABLE `expenses` DISABLE KEYS */;
INSERT INTO `expenses` (`id`,`category`,`amount`,`exp_date`,`comment`) VALUES (1,'Аренда',30000.00,'2026-09-01','Аренда помещения'),(2,'Материалы',8000.00,'2026-09-10','Краска, лаки, расходники'),(3,'Коммуналка',5000.00,'2026-09-15',NULL),(4,'Материалы',2000.00,'2026-10-20','Пеленки');
/*!40000 ALTER TABLE `expenses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `masters`
--

DROP TABLE IF EXISTS `masters`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `masters` (
                           `id` bigint NOT NULL AUTO_INCREMENT,
                           `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                           `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
                           `specialization` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                           `hired_date` date NOT NULL,
                           `is_active` tinyint(1) NOT NULL DEFAULT '1',
                           `base_salary` int NOT NULL DEFAULT '20000',
                           `staff_id` bigint DEFAULT NULL,
                           PRIMARY KEY (`id`),
                           KEY `fk_master_staff` (`staff_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `masters`
--

LOCK TABLES `masters` WRITE;
/*!40000 ALTER TABLE `masters` DISABLE KEYS */;
INSERT INTO `masters` (`id`,`full_name`,`phone`,`specialization`,`hired_date`,`is_active`,`base_salary`) VALUES (1,'Смирнова Анна','+79111111111','СПА','2024-03-01',1,20000),(2,'Козлова Елена','+79222222222','Массажит','2024-06-15',1,20000),(3,'Фёдорова Ольга','+79333333333','Косметолог','2025-01-10',1,20000),(5,'Бурмистрова Наталия','89115242349','Лапкожмякание','2026-10-16',1,20000);
/*!40000 ALTER TABLE `masters` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payments`
--

DROP TABLE IF EXISTS `payments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payments` (
                            `id` bigint NOT NULL AUTO_INCREMENT,
                            `appointment_id` bigint NOT NULL,
                            `amount` decimal(10,2) NOT NULL,
                            `discount_percent` decimal(5,2) NOT NULL DEFAULT '0.00',
                            `discount_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
                            `discount_reason` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                            `vat_rate` decimal(5,2) NOT NULL DEFAULT '22.00',
                            `vat_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
                            `method` enum('cash','card') COLLATE utf8mb4_unicode_ci NOT NULL,
                            `paid_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            PRIMARY KEY (`id`),
                            KEY `appointment_id` (`appointment_id`),
                            CONSTRAINT `payments_ibfk_1` FOREIGN KEY (`appointment_id`) REFERENCES `appointments` (`id`),
                            CONSTRAINT `payments_chk_1` CHECK ((`amount` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payments`
--

LOCK TABLES `payments` WRITE;
/*!40000 ALTER TABLE `payments` DISABLE KEYS */;
INSERT INTO `payments` (`id`,`appointment_id`,`amount`,`method`,`paid_at`) VALUES (1,1,1500.00,'cash','2026-09-05 10:45:00'),(2,2,1800.00,'card','2026-09-05 14:50:00'),(3,3,3500.00,'card','2026-09-08 12:10:00'),(4,4,2500.00,'cash','2026-09-10 13:00:00'),(5,5,2200.00,'card','2026-09-12 16:05:00'),(6,6,1500.00,'cash','2026-09-15 10:40:00'),(7,7,2000.00,'card','2026-09-18 13:55:00'),(8,9,1800.00,'card','2026-10-21 16:03:25'),(9,11,1500.00,'cash','2026-10-21 17:15:56'),(10,13,1500.00,'cash','2026-10-21 17:16:45'),(11,14,2500.00,'card','2026-10-21 17:28:04'),(12,15,3500.00,'cash','2026-10-21 17:29:07'),(13,16,2500.00,'cash','2026-10-21 17:30:19'),(14,10,1500.00,'cash','2026-10-29 22:20:11'),(15,18,2200.00,'cash','2026-10-29 22:20:19'),(16,21,1800.00,'cash','2026-10-29 22:35:03'),(17,19,1500.00,'cash','2026-10-29 22:37:12'),(18,23,2500.01,'card','2026-10-30 00:14:31'),(20,26,2200.00,'cash','2026-10-30 00:19:27'),(22,28,2500.00,'cash','2026-10-30 00:27:45');
/*!40000 ALTER TABLE `payments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `procedures_types`
--

DROP TABLE IF EXISTS `procedures_types`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `procedures_types` (
                                    `id` bigint NOT NULL AUTO_INCREMENT,
                                    `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                                    `percent_rate` decimal(5,2) NOT NULL,
                                    PRIMARY KEY (`id`),
                                    UNIQUE KEY `name` (`name`),
                                    CONSTRAINT `procedures_types_chk_1` CHECK (((`percent_rate` >= 0) and (`percent_rate` <= 100)))
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `procedures_types`
--

LOCK TABLES `procedures_types` WRITE;
/*!40000 ALTER TABLE `procedures_types` DISABLE KEYS */;
INSERT INTO `procedures_types` VALUES (1,'СПА',45.00),(2,'Массаж',50.00),(3,'Косметология',60.00),(4,'Лапкожмякание',15.00);
/*!40000 ALTER TABLE `procedures_types` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `salaries`
--

DROP TABLE IF EXISTS `salaries`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `salaries` (
                            `id` bigint NOT NULL AUTO_INCREMENT,
                            `master_id` bigint DEFAULT NULL,
                            `period` char(7) COLLATE utf8mb4_unicode_ci NOT NULL,
                            `base_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
                            `percent_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
                            `total` decimal(10,2) NOT NULL,
                            `paid_at` datetime DEFAULT NULL,
                            `staff_id` bigint DEFAULT NULL,
                            `bonus_percent` decimal(5,2) DEFAULT NULL,
                            `ndfl_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
                            `net_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
                            `paid_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
                            PRIMARY KEY (`id`),
                            KEY `idx_salary_master` (`master_id`),
                            KEY `fk_salary_staff` (`staff_id`),
                            CONSTRAINT `fk_salary_staff` FOREIGN KEY (`staff_id`) REFERENCES `staff` (`id`),
                            CONSTRAINT `salaries_ibfk_1` FOREIGN KEY (`master_id`) REFERENCES `masters` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `salaries`
--

LOCK TABLES `salaries` WRITE;
/*!40000 ALTER TABLE `salaries` DISABLE KEYS */;
INSERT INTO `salaries` (`id`,`master_id`,`period`,`base_amount`,`percent_amount`,`total`,`paid_at`,`staff_id`,`bonus_percent`) VALUES (1,1,'2026-09',20000.00,975.00,20975.00,'2026-10-21 14:14:42',NULL,NULL),(2,2,'2026-09',20000.00,800.00,20800.00,'2026-10-03 10:00:00',NULL,NULL),(3,3,'2026-09',20000.00,2700.00,22700.00,'2026-10-21 14:28:28',NULL,NULL),(4,1,'2026-10',20000.00,0.00,20000.00,'2026-10-21 14:17:18',NULL,NULL),(5,3,'2026-10',20000.00,3000.00,23000.00,'2026-10-23 13:16:36',NULL,NULL),(6,2,'2026-10',20000.00,900.00,20900.00,'2026-11-11 12:14:11',NULL,NULL),(7,5,'2026-08',20000.00,1100.00,21100.00,'2026-10-29 19:22:40',NULL,NULL),(12,5,'2026-10',20000.00,2250.00,22250.00,'2026-10-29 21:25:45',NULL,NULL),(14,NULL,'2026-10',30000.00,3000.00,33000.00,NULL,1,10.00);
/*!40000 ALTER TABLE `salaries` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `services`
--

DROP TABLE IF EXISTS `services`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `services` (
                            `id` bigint NOT NULL AUTO_INCREMENT,
                            `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                            `category` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                            `price` decimal(10,2) NOT NULL,
                            `type_id` bigint NOT NULL,
                            `duration_min` int NOT NULL DEFAULT '60',
                            `is_active` tinyint(1) NOT NULL DEFAULT '1',
                            PRIMARY KEY (`id`),
                            KEY `type_id` (`type_id`),
                            CONSTRAINT `services_ibfk_1` FOREIGN KEY (`type_id`) REFERENCES `procedures_types` (`id`),
                            CONSTRAINT `services_chk_1` CHECK ((`price` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `services`
--

LOCK TABLES `services` WRITE;
/*!40000 ALTER TABLE `services` DISABLE KEYS */;
INSERT INTO `services` VALUES (1,'Фруктовое удовольствие','СПА',1500.00,1,60,1),(2,'Шоколадное наслаждение','СПА',3500.00,1,120,1),(3,'Общий массаж тела','Массаж',1800.00,2,90,1),(4,'Фейслифтинг','Массаж',2200.00,2,90,1),(5,'Механическая чистка лица','Косметология',2500.00,3,60,1),(6,'Миндальный пилинг','Косметология',2000.00,3,45,1),(7,'Для мужчин','СПА',2500.00,1,90,1),(8,'Медовое обертывание777','Лапкожмякание',1200.00,4,40,1);
/*!40000 ALTER TABLE `services` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `staff`
--

DROP TABLE IF EXISTS `staff`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `staff` (
                         `id` bigint NOT NULL AUTO_INCREMENT,
                         `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                         `job_title` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                         `base_salary` int NOT NULL DEFAULT '0',
                         `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                         `email` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                         `hired_date` date NOT NULL,
                         `is_active` tinyint(1) NOT NULL DEFAULT '1',
                         `user_id` bigint DEFAULT NULL,
                         PRIMARY KEY (`id`),
                         KEY `fk_staff_user` (`user_id`),
                         CONSTRAINT `fk_staff_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `staff`
--

LOCK TABLES `staff` WRITE;
/*!40000 ALTER TABLE `staff` DISABLE KEYS */;
INSERT INTO `staff` VALUES (1,'Иванова Мария Сергеевна','Директор',30000,'+79969342968','director@gmail.com','2026-10-01',1,1);
/*!40000 ALTER TABLE `staff` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
                         `id` bigint NOT NULL AUTO_INCREMENT,
                         `login` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
                         `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
                         `role` enum('DIRECTOR','ADMIN') COLLATE utf8mb4_unicode_ci NOT NULL,
                         `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                         `is_active` tinyint(1) NOT NULL DEFAULT '1',
                         `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                         `email` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                         PRIMARY KEY (`id`),
                         UNIQUE KEY `login` (`login`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'director','$2a$10$YX7pQDW2IZpXj5.a/1mEn.pW/BobrI/wKmOsT16ul0d2W/d6.bi2.','DIRECTOR','Иванова Мария Сергеевна',1,NULL,NULL),(2,'admin','$2a$10$3aiN6wI0Z3Q.xFnT7dtfYux9n6KFjlarkmuYKSs6vJTbzydls8nVy','ADMIN','Петрова Анна Викторовна',1,NULL,NULL);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'beauty_salon'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
-- ------------------------------------------------------------------
-- Ограничения и пересчёт полей, добавленных после загрузки данных
-- ------------------------------------------------------------------

-- визиты, которые ссылались на удалённые начисления, отвязываем
UPDATE `appointments` SET `salary_id` = NULL WHERE `salary_id` IN (9, 11, 13, 15);

-- НДС, включённый в сумму оплаты (22/122)
UPDATE `payments`
SET `vat_amount` = ROUND(`amount` * `vat_rate` / (100 + `vat_rate`), 2)
WHERE `amount` > 0;

-- НДФЛ 13%, сумма на руки, выплаченная сумма
UPDATE `salaries` SET
                      `ndfl_amount` = ROUND(`total` * 0.13, 2),
                      `net_amount`  = `total` - ROUND(`total` * 0.13, 2),
                      `paid_amount` = IF(`paid_at` IS NULL, 0, `total` - ROUND(`total` * 0.13, 2));

ALTER TABLE `salaries`
    ADD UNIQUE KEY `uq_salary_master_period` (`master_id`, `period`),
    ADD UNIQUE KEY `uq_salary_staff_period` (`staff_id`, `period`);

ALTER TABLE `expenses`
    ADD UNIQUE KEY `uq_exp_recurring_period` (`recurring_id`, `recurring_period`),
    ADD CONSTRAINT `fk_exp_recurring` FOREIGN KEY (`recurring_id`)
        REFERENCES `recurring_expenses` (`id`) ON DELETE SET NULL;

ALTER TABLE `masters`
    ADD CONSTRAINT `fk_master_staff` FOREIGN KEY (`staff_id`)
        REFERENCES `staff` (`id`);

/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-16 16:10:23