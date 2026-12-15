-- =====================================================================
-- Skill Bridge schema (database name remains skillswap) (MySQL 8.0.16+ because of CHECK constraints)
-- Run:  mysql -u root -p < database/skillswap_schema.sql
-- Safe to run more than once (CREATE ... IF NOT EXISTS).
-- To start completely fresh, uncomment the DROP block below first.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS skillswap
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE skillswap;

-- DROP TABLE IF EXISTS messages;
-- DROP TABLE IF EXISTS reviews;
-- DROP TABLE IF EXISTS bookings;
-- DROP TABLE IF EXISTS user_skills;
-- DROP TABLE IF EXISTS skills;
-- DROP TABLE IF EXISTS users;

CREATE TABLE IF NOT EXISTS users (
  user_id       INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(80)  NOT NULL,
  email         VARCHAR(120) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  department    VARCHAR(60),
  bio           TEXT,
  role          ENUM('STUDENT','ADMIN') NOT NULL DEFAULT 'STUDENT',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_email UNIQUE (email)          -- no duplicate emails
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS skills (
  skill_id   INT AUTO_INCREMENT PRIMARY KEY,
  skill_name VARCHAR(80) NOT NULL,
  category   VARCHAR(50) NOT NULL DEFAULT 'General',
  CONSTRAINT uq_skills_name UNIQUE (skill_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS user_skills (
  user_skill_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id       INT NOT NULL,
  skill_id      INT NOT NULL,
  skill_type    ENUM('TEACH','LEARN') NOT NULL,
  proficiency   ENUM('BEGINNER','INTERMEDIATE','ADVANCED','EXPERT') NULL,  -- only used for TEACH
  -- same skill may be TEACH and LEARN, but never the same type twice:
  CONSTRAINT uq_user_skill_type UNIQUE (user_id, skill_id, skill_type),
  CONSTRAINT fk_us_user  FOREIGN KEY (user_id)  REFERENCES users(user_id)   ON DELETE CASCADE,
  CONSTRAINT fk_us_skill FOREIGN KEY (skill_id) REFERENCES skills(skill_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
  booking_id     INT AUTO_INCREMENT PRIMARY KEY,
  teacher_id     INT NOT NULL,
  learner_id     INT NOT NULL,
  skill_id       INT NOT NULL,
  scheduled_at   DATETIME NOT NULL,
  duration_hours DECIMAL(3,1) NOT NULL DEFAULT 1.0,
  status         ENUM('REQUESTED','CONFIRMED','DECLINED','COMPLETED','CANCELLED')
                 NOT NULL DEFAULT 'REQUESTED',
  -- Generated column: equals scheduled_at only while the booking is CONFIRMED, otherwise NULL.
  -- A UNIQUE index on (teacher_id, confirmed_slot) therefore lets the DATABASE guarantee that a
  -- teacher never has two CONFIRMED bookings for one slot (NULLs are ignored by UNIQUE).
  confirmed_slot DATETIME GENERATED ALWAYS AS
                 (CASE WHEN status = 'CONFIRMED' THEN scheduled_at ELSE NULL END) STORED,
  CONSTRAINT uq_teacher_confirmed_slot UNIQUE (teacher_id, confirmed_slot),
  CONSTRAINT chk_duration CHECK (duration_hours > 0),
  CONSTRAINT fk_b_teacher FOREIGN KEY (teacher_id) REFERENCES users(user_id)   ON DELETE RESTRICT,
  CONSTRAINT fk_b_learner FOREIGN KEY (learner_id) REFERENCES users(user_id)   ON DELETE RESTRICT,
  CONSTRAINT fk_b_skill   FOREIGN KEY (skill_id)   REFERENCES skills(skill_id) ON DELETE RESTRICT,
  INDEX idx_b_learner_skill (learner_id, skill_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reviews (
  review_id    INT AUTO_INCREMENT PRIMARY KEY,
  booking_id   INT NOT NULL,
  reviewer_id  INT NOT NULL,
  rating       TINYINT NOT NULL,
  comment_text TEXT,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_review_booking UNIQUE (booking_id),           -- one review per booking
  CONSTRAINT chk_rating CHECK (rating BETWEEN 1 AND 5),
  CONSTRAINT fk_r_booking  FOREIGN KEY (booking_id)  REFERENCES bookings(booking_id) ON DELETE RESTRICT,
  CONSTRAINT fk_r_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(user_id)       ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS messages (
  message_id  INT AUTO_INCREMENT PRIMARY KEY,
  sender_id   INT NOT NULL,
  receiver_id INT NOT NULL,
  booking_id  INT NULL,
  body        TEXT NOT NULL,
  sent_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_m_sender   FOREIGN KEY (sender_id)   REFERENCES users(user_id)       ON DELETE RESTRICT,
  CONSTRAINT fk_m_receiver FOREIGN KEY (receiver_id) REFERENCES users(user_id)       ON DELETE RESTRICT,
  CONSTRAINT fk_m_booking  FOREIGN KEY (booking_id)  REFERENCES bookings(booking_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- SkillBridge enhancement tables (safe to execute repeatedly)
CREATE TABLE IF NOT EXISTS teacher_availability (
 slot_id INT AUTO_INCREMENT PRIMARY KEY, teacher_id INT NOT NULL, start_at DATETIME NOT NULL, end_at DATETIME NOT NULL,
 is_available BOOLEAN NOT NULL DEFAULT TRUE, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_av_teacher FOREIGN KEY (teacher_id) REFERENCES users(user_id) ON DELETE CASCADE,
 CONSTRAINT chk_av_time CHECK (end_at > start_at), INDEX idx_av_teacher_time(teacher_id,start_at)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS notifications (
 notification_id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, type VARCHAR(40) NOT NULL, body TEXT NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, is_read BOOLEAN NOT NULL DEFAULT FALSE,
 CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE, INDEX idx_notification_user(user_id,created_at)
) ENGINE=InnoDB;

-- Notification history for booking status changes and new messages.
DROP TRIGGER IF EXISTS trg_booking_notification;
DELIMITER $$
CREATE TRIGGER trg_booking_notification AFTER UPDATE ON bookings
FOR EACH ROW
BEGIN
  IF OLD.status <> NEW.status THEN
    INSERT INTO notifications(user_id,type,body) VALUES
      (NEW.teacher_id,'BOOKING_STATUS',CONCAT('Booking #',NEW.booking_id,' status changed to ',NEW.status)),
      (NEW.learner_id,'BOOKING_STATUS',CONCAT('Booking #',NEW.booking_id,' status changed to ',NEW.status));
  END IF;
END$$
DROP TRIGGER IF EXISTS trg_message_notification$$
CREATE TRIGGER trg_message_notification AFTER INSERT ON messages
FOR EACH ROW
BEGIN
  INSERT INTO notifications(user_id,type,body) VALUES
    (NEW.receiver_id,'NEW_MESSAGE',CONCAT('New message received: ',LEFT(NEW.body,180)));
END$$
DELIMITER ;
