-- V1__baseline.sql
-- Baseline file recording schema version 1.
-- May contain metadata changes (e.g., flyway_schema_history entry).
-- Table order respects foreign key dependencies.

CREATE TABLE `admins` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,

  `password` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK47bvqemyk6vlm0w7crc3opdd4` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `colleges` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `address` varchar(255) DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `status` enum('APPROVED','PENDING','REJECTED') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKl0u6p95k2j66jjhoyh7114w84` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `companies` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `status` enum('APPROVED','PENDING','REJECTED') NOT NULL,
  `website` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKqjgsqh1oq7xhof2tdte9l7e2b` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `campus_drives` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `decline_note` varchar(1000) DEFAULT NULL,
  `expires_at` datetime(6) DEFAULT NULL,
  `previous_drive_id` bigint DEFAULT NULL,
  `proposed_requirements` varchar(2000) NOT NULL,
  `requested_at` datetime(6) DEFAULT NULL,
  `responded_at` datetime(6) DEFAULT NULL,
  `status` enum('ACCEPTED','DECLINED','EXPIRED','REQUESTED') NOT NULL,
  `college_id` bigint NOT NULL,
  `company_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK4bpg5tjxk0482wnssxn4m7u05` (`college_id`),
  KEY `FKsd6nbb5vtkfnjltbfwc656kcj` (`company_id`),
  CONSTRAINT `FK4bpg5tjxk0482wnssxn4m7u05` FOREIGN KEY (`college_id`) REFERENCES `colleges` (`id`),
  CONSTRAINT `FKsd6nbb5vtkfnjltbfwc656kcj` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `jobs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `description` varchar(2000) DEFAULT NULL,
  `min_cgpa` double DEFAULT NULL,
  `published_at` datetime(6) DEFAULT NULL,
  `requirements` varchar(2000) DEFAULT NULL,
  `title` varchar(255) NOT NULL,
  `campus_drive_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKjr261hcdb3fdl72oh0hsb53og` (`campus_drive_id`),
  CONSTRAINT `FKendomsyjkrt69fkujyffqhcji` FOREIGN KEY (`campus_drive_id`) REFERENCES `campus_drives` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `students` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cgpa` double DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `skills` varchar(1000) DEFAULT NULL,
  `college_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKe2rndfrsx22acpq2ty1caeuyw` (`email`),
  KEY `FK5m8jbc0pre8wg5u8wfgylnfv7` (`college_id`),
  CONSTRAINT `FK5m8jbc0pre8wg5u8wfgylnfv7` FOREIGN KEY (`college_id`) REFERENCES `colleges` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `applications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `applied_at` datetime(6) DEFAULT NULL,
  `decided_at` datetime(6) DEFAULT NULL,
  `rejection_reason` varchar(500) DEFAULT NULL,
  `status` enum('APPLIED','FORWARDED_TO_COMPANY','REJECTED_BY_COLLEGE','REJECTED_BY_COMPANY','SELECTED','SHORTLISTED_BY_COLLEGE') NOT NULL,
  `job_id` bigint NOT NULL,
  `student_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKrdhycd1y4yxvki1my933efvko` (`job_id`,`student_id`),
  KEY `FKbxjuiec753shgoyw6x0l8opn8` (`student_id`),
  CONSTRAINT `FK65weib1lru9dkrbto5pv389vi` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`),
  CONSTRAINT `FKbxjuiec753shgoyw6x0l8opn8` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;