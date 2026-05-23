-- MySQL 8.x 业务库（与 SQLAlchemy 模型一致）。使用前先 CREATE DATABASE。
-- 连接串示例：DATABASE_URL=mysql+pymysql://user:pass@127.0.0.1:3306/homestay?charset=utf8mb4

CREATE TABLE IF NOT EXISTS `user` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL,
  `password_hash` VARCHAR(256) NOT NULL,
  `kaggle_reviewer_id` BIGINT NULL,
  `is_admin` TINYINT(1) NOT NULL DEFAULT 0,
  `created_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_username` (`username`),
  KEY `ix_user_kaggle_reviewer_id` (`kaggle_reviewer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `listing` (
  `id` BIGINT NOT NULL,
  `name` VARCHAR(512) NULL,
  `price` DECIMAL(12,2) NOT NULL,
  `neighbourhood` VARCHAR(200) NULL,
  `district` VARCHAR(200) NULL,
  `city` VARCHAR(120) NULL,
  `room_type` VARCHAR(80) NULL,
  `latitude` DOUBLE NULL,
  `longitude` DOUBLE NULL,
  `reviews_count` INT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_listing_city` (`city`),
  KEY `ix_listing_neighbourhood` (`neighbourhood`),
  KEY `ix_listing_room_type` (`room_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `user_listing_interaction` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `listing_id` BIGINT NOT NULL,
  `rating` FLOAT NOT NULL,
  `interaction_type` VARCHAR(32) NULL,
  `created_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_listing` (`user_id`, `listing_id`),
  KEY `ix_interaction_user` (`user_id`),
  KEY `ix_interaction_listing` (`listing_id`),
  CONSTRAINT `fk_interaction_listing` FOREIGN KEY (`listing_id`) REFERENCES `listing` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `booking` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL,
  `listing_id` BIGINT NOT NULL,
  `check_in` DATE NOT NULL,
  `check_out` DATE NOT NULL,
  `nights` INT NOT NULL,
  `total_price` DECIMAL(14,2) NOT NULL,
  `status` VARCHAR(20) NOT NULL DEFAULT 'confirmed',
  `created_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  KEY `ix_booking_user` (`user_id`),
  KEY `ix_booking_listing` (`listing_id`),
  KEY `ix_booking_check_in` (`check_in`),
  CONSTRAINT `fk_booking_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_booking_listing` FOREIGN KEY (`listing_id`) REFERENCES `listing` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
