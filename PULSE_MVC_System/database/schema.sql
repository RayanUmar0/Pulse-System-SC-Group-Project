-- PULSE system schema (MySQL 8+): full FRESH-INSTALL schema.
-- For an existing database never run DROP; apply database/migrations with ./migrate.sh instead.

CREATE DATABASE IF NOT EXISTS pulse_system
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE pulse_system;

-- which migration files are already part of this database
CREATE TABLE IF NOT EXISTS schema_migration (
    version           VARCHAR(80) NOT NULL,
    applied_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (version)
) ENGINE=InnoDB;

-- lookup list: doctor specialties (grows when a doctor types a new one)
CREATE TABLE IF NOT EXISTS specialty (
    specialty_id      BIGINT NOT NULL AUTO_INCREMENT,
    specialty_name    VARCHAR(60) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (specialty_id),
    UNIQUE KEY uq_specialty_name (specialty_name)
) ENGINE=InnoDB;

-- lookup list: lab test categories (grows when an admin types a new one)
CREATE TABLE IF NOT EXISTS test_category (
    category_id       BIGINT NOT NULL AUTO_INCREMENT,
    category_name     VARCHAR(60) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (category_id),
    UNIQUE KEY uq_test_category_name (category_name)
) ENGINE=InnoDB;

-- lookup list: payment methods (an administrator adds them in Dropdown Lists)
CREATE TABLE IF NOT EXISTS payment_method (
    method_id         BIGINT NOT NULL AUTO_INCREMENT,
    method_name       VARCHAR(20) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (method_id),
    UNIQUE KEY uq_payment_method_name (method_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS location (
    location_id       BIGINT NOT NULL AUTO_INCREMENT,
    address_line      VARCHAR(120) NOT NULL,
    city              VARCHAR(50) NOT NULL,
    region            VARCHAR(50) NULL,
    postal_code       VARCHAR(12) NULL,
    PRIMARY KEY (location_id),
    KEY idx_location_city (city)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS user_account (
    user_id           BIGINT NOT NULL AUTO_INCREMENT,
    full_name         VARCHAR(100) NOT NULL,
    email             VARCHAR(150) NOT NULL,
    password_hash     VARCHAR(255) NOT NULL,
    role              VARCHAR(20) NOT NULL,
    account_status    VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_user_email (email),
    KEY idx_user_role_status (role, account_status),
    CONSTRAINT chk_user_role CHECK (role IN ('PATIENT','DOCTOR','LAB_TECHNICIAN','ADMIN')),
    CONSTRAINT chk_user_status CHECK (account_status IN ('ACTIVE','INACTIVE'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS patient_profile (
    user_id           BIGINT NOT NULL,
    contact_number    VARCHAR(16) NULL,
    date_of_birth     DATE NULL,
    location_id       BIGINT NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_patient_user FOREIGN KEY (user_id) REFERENCES user_account(user_id),
    CONSTRAINT fk_patient_location FOREIGN KEY (location_id) REFERENCES location(location_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS doctor_profile (
    user_id           BIGINT NOT NULL,
    specialization    VARCHAR(60) NOT NULL DEFAULT '',   -- legacy text, no longer read
    specialty_id      BIGINT NULL,
    qualifications    VARCHAR(200) NOT NULL DEFAULT '',
    experience_years  SMALLINT NULL,
    location_id       BIGINT NULL,
    contact_number    VARCHAR(16) NULL,
    consultation_fee  DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    profile_active    BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (user_id),
    KEY idx_doctor_specialty (specialization),
    CONSTRAINT fk_doctor_user FOREIGN KEY (user_id) REFERENCES user_account(user_id),
    CONSTRAINT fk_doctor_location FOREIGN KEY (location_id) REFERENCES location(location_id),
    CONSTRAINT fk_doctor_specialty FOREIGN KEY (specialty_id) REFERENCES specialty(specialty_id),
    CONSTRAINT chk_doctor_experience CHECK (experience_years IS NULL OR experience_years BETWEEN 0 AND 70),
    CONSTRAINT chk_doctor_fee CHECK (consultation_fee >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS laboratory (
    lab_id            BIGINT NOT NULL AUTO_INCREMENT,
    lab_name          VARCHAR(80) NOT NULL,
    location_id       BIGINT NOT NULL,
    contact_number    VARCHAR(16) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (lab_id),
    KEY idx_lab_location (location_id),
    CONSTRAINT fk_lab_location FOREIGN KEY (location_id) REFERENCES location(location_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS lab_technician_profile (
    user_id           BIGINT NOT NULL,
    lab_id            BIGINT NOT NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_tech_user FOREIGN KEY (user_id) REFERENCES user_account(user_id),
    CONSTRAINT fk_tech_lab FOREIGN KEY (lab_id) REFERENCES laboratory(lab_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS lab_test (
    test_id           BIGINT NOT NULL AUTO_INCREMENT,
    lab_id            BIGINT NOT NULL,
    test_name         VARCHAR(80) NOT NULL,
    category          VARCHAR(40) NOT NULL DEFAULT '',   -- legacy text, no longer read
    category_id       BIGINT NULL,
    price             DECIMAL(10,2) NOT NULL,
    preparation       VARCHAR(500) NOT NULL DEFAULT '',
    available         BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (test_id),
    UNIQUE KEY uq_lab_test_name (lab_id, test_name),
    KEY idx_test_name (test_name),
    KEY idx_test_category (category),
    CONSTRAINT fk_test_lab FOREIGN KEY (lab_id) REFERENCES laboratory(lab_id),
    CONSTRAINT fk_test_category FOREIGN KEY (category_id) REFERENCES test_category(category_id),
    CONSTRAINT chk_test_price CHECK (price >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS doctor_schedule (
    schedule_id       BIGINT NOT NULL AUTO_INCREMENT,
    doctor_id         BIGINT NOT NULL,
    slot_date         DATE NOT NULL,
    start_time        TIME NOT NULL,
    end_time          TIME NOT NULL,
    slot_status       VARCHAR(12) NOT NULL DEFAULT 'AVAILABLE',
    PRIMARY KEY (schedule_id),
    UNIQUE KEY uq_doctor_slot_start (doctor_id, slot_date, start_time),
    KEY idx_schedule_search (slot_date, slot_status),
    CONSTRAINT fk_schedule_doctor FOREIGN KEY (doctor_id) REFERENCES doctor_profile(user_id),
    CONSTRAINT chk_schedule_status CHECK (slot_status IN ('AVAILABLE','UNAVAILABLE','BOOKED')),
    CONSTRAINT chk_schedule_time CHECK (end_time > start_time)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS doctor_appointment (
    appointment_id       BIGINT NOT NULL AUTO_INCREMENT,
    patient_id           BIGINT NOT NULL,
    schedule_id          BIGINT NOT NULL,
    appointment_type     VARCHAR(12) NOT NULL,
    reason               VARCHAR(200) NOT NULL DEFAULT '',
    appointment_status   VARCHAR(15) NOT NULL DEFAULT 'CONFIRMED',
    created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active_schedule_id   BIGINT GENERATED ALWAYS AS
      (CASE WHEN appointment_status IN ('CONFIRMED','COMPLETED') THEN schedule_id ELSE NULL END) STORED,
    PRIMARY KEY (appointment_id),
    UNIQUE KEY uq_active_schedule_booking (active_schedule_id),
    KEY idx_appointment_patient (patient_id, appointment_status),
    CONSTRAINT fk_appointment_patient FOREIGN KEY (patient_id) REFERENCES patient_profile(user_id),
    CONSTRAINT fk_appointment_schedule FOREIGN KEY (schedule_id) REFERENCES doctor_schedule(schedule_id),
    CONSTRAINT chk_appointment_type CHECK (appointment_type IN ('ONLINE','PHYSICAL')),
    CONSTRAINT chk_appointment_status CHECK (appointment_status IN ('CONFIRMED','COMPLETED','CANCELLED'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS lab_test_record (
    record_id          BIGINT NOT NULL AUTO_INCREMENT,
    patient_id         BIGINT NOT NULL,
    test_id            BIGINT NOT NULL,
    appointment_date   DATE NOT NULL,
    appointment_time   TIME NOT NULL,
    record_status      VARCHAR(12) NOT NULL DEFAULT 'BOOKED',
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (record_id),
    KEY idx_test_record_patient (patient_id, appointment_date),
    KEY idx_test_record_test (test_id),
    CONSTRAINT fk_test_record_patient FOREIGN KEY (patient_id) REFERENCES patient_profile(user_id),
    CONSTRAINT fk_test_record_test FOREIGN KEY (test_id) REFERENCES lab_test(test_id),
    CONSTRAINT chk_test_record_status CHECK (record_status IN ('BOOKED','COMPLETED','CANCELLED'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS lab_test_result (
    result_id          BIGINT NOT NULL AUTO_INCREMENT,
    record_id          BIGINT NOT NULL,
    report_date        DATE NOT NULL,
    file_name          VARCHAR(120) NOT NULL,
    mime_type          VARCHAR(40) NOT NULL,
    file_content       MEDIUMBLOB NOT NULL,
    uploaded_by        BIGINT NOT NULL,
    uploaded_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (result_id),
    UNIQUE KEY uq_result_per_test_record (record_id),
    CONSTRAINT fk_result_record FOREIGN KEY (record_id) REFERENCES lab_test_record(record_id),
    CONSTRAINT fk_result_technician FOREIGN KEY (uploaded_by) REFERENCES lab_technician_profile(user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payment (
    payment_id                   BIGINT NOT NULL AUTO_INCREMENT,
    patient_id                   BIGINT NOT NULL,
    appointment_id               BIGINT NULL,
    lab_record_id                BIGINT NULL,
    payment_method                VARCHAR(20) NOT NULL,
    account_or_mobile             VARCHAR(20) NULL,
    transaction_reference         VARCHAR(100) NULL,
    amount                        DECIMAL(10,2) NOT NULL,
    payment_status                VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    receipt_number                VARCHAR(40) NOT NULL,
    successful_appointment_id     BIGINT GENERATED ALWAYS AS
      (CASE WHEN payment_status = 'SUCCESS' THEN appointment_id ELSE NULL END) STORED,
    successful_lab_record_id      BIGINT GENERATED ALWAYS AS
      (CASE WHEN payment_status = 'SUCCESS' THEN lab_record_id ELSE NULL END) STORED,
    created_at                    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (payment_id),
    UNIQUE KEY uq_successful_appointment_payment (successful_appointment_id),
    UNIQUE KEY uq_successful_lab_payment (successful_lab_record_id),
    UNIQUE KEY uq_payment_receipt (receipt_number),
    CONSTRAINT fk_payment_patient FOREIGN KEY (patient_id) REFERENCES patient_profile(user_id),
    CONSTRAINT fk_payment_appointment FOREIGN KEY (appointment_id) REFERENCES doctor_appointment(appointment_id),
    CONSTRAINT fk_payment_lab_record FOREIGN KEY (lab_record_id) REFERENCES lab_test_record(record_id),
    CONSTRAINT chk_payment_target CHECK ((appointment_id IS NULL) <> (lab_record_id IS NULL)),
    CONSTRAINT chk_payment_status CHECK (payment_status IN ('PENDING','SUCCESS','FAILED','REFUNDED')),
    CONSTRAINT chk_payment_amount CHECK (amount > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS disease (
    disease_id          BIGINT NOT NULL AUTO_INCREMENT,
    disease_name        VARCHAR(80) NOT NULL,
    symptoms            VARCHAR(500) NOT NULL,
    causes              VARCHAR(500) NOT NULL DEFAULT '',
    description         VARCHAR(1000) NOT NULL,
    treatment_info      VARCHAR(1000) NOT NULL DEFAULT '',
    related_specialty   VARCHAR(60) NOT NULL DEFAULT '',   -- legacy text, no longer read
    specialty_id        BIGINT NULL,
    updated_by          BIGINT NULL,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (disease_id),
    UNIQUE KEY uq_disease_name (disease_name),
    CONSTRAINT fk_disease_admin FOREIGN KEY (updated_by) REFERENCES user_account(user_id),
    CONSTRAINT fk_disease_specialty FOREIGN KEY (specialty_id) REFERENCES specialty(specialty_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS consultation (
    consultation_id       BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id        BIGINT NOT NULL,
    attendance_status     VARCHAR(8) NOT NULL,
    symptoms              VARCHAR(500) NOT NULL,
    diagnosis_notes       VARCHAR(1000) NOT NULL DEFAULT '',
    doctor_advice         VARCHAR(1000) NOT NULL DEFAULT '',
    consultation_status  VARCHAR(12) NOT NULL DEFAULT 'COMPLETED',
    completed_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (consultation_id),
    UNIQUE KEY uq_consultation_appointment (appointment_id),
    CONSTRAINT fk_consultation_appointment FOREIGN KEY (appointment_id) REFERENCES doctor_appointment(appointment_id),
    CONSTRAINT chk_consultation_attendance CHECK (attendance_status IN ('PRESENT','ABSENT')),
    CONSTRAINT chk_consultation_status CHECK (consultation_status IN ('INCOMPLETE','COMPLETED'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS consultation_disease (
    consultation_id   BIGINT NOT NULL,
    disease_id        BIGINT NOT NULL,
    PRIMARY KEY (consultation_id, disease_id),
    CONSTRAINT fk_consultation_disease_consultation FOREIGN KEY (consultation_id) REFERENCES consultation(consultation_id),
    CONSTRAINT fk_consultation_disease_disease FOREIGN KEY (disease_id) REFERENCES disease(disease_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS prescription (
    prescription_id   BIGINT NOT NULL AUTO_INCREMENT,
    consultation_id   BIGINT NOT NULL,
    medicine_name     VARCHAR(100) NOT NULL,
    instructions      VARCHAR(500) NOT NULL,
    issued_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (prescription_id),
    UNIQUE KEY uq_prescription_consultation (consultation_id),
    CONSTRAINT fk_prescription_consultation FOREIGN KEY (consultation_id) REFERENCES consultation(consultation_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS account_change_log (
    log_id            BIGINT NOT NULL AUTO_INCREMENT,
    admin_id          BIGINT NOT NULL,
    target_user_id    BIGINT NOT NULL,
    action_name       VARCHAR(30) NOT NULL,
    changed_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (log_id),
    KEY idx_account_log_target (target_user_id, changed_at),
    CONSTRAINT fk_account_log_admin FOREIGN KEY (admin_id) REFERENCES user_account(user_id),
    CONSTRAINT fk_account_log_target FOREIGN KEY (target_user_id) REFERENCES user_account(user_id)
) ENGINE=InnoDB;

-- a fresh install already contains every change from these migrations
INSERT IGNORE INTO schema_migration (version) VALUES ('001_lookup_tables.sql');
INSERT IGNORE INTO schema_migration (version) VALUES ('002_payment_method.sql');
INSERT IGNORE INTO schema_migration (version) VALUES ('003_cash_demo_payment_method.sql');
INSERT IGNORE INTO payment_method (method_name) VALUES ('EasyPaisa (demo)'), ('JazzCash (demo)'), ('Cash (demo)');
