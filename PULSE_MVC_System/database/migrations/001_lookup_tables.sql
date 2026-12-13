-- 001: lookup tables for dynamic dropdowns (specialty, test category) and wider name/email columns.
-- Safe on an existing database: nothing is dropped or truncated, existing text values are copied
-- into the new lookup tables first, and every new foreign key column starts as NULL.
-- The MigrationRunner records this file in schema_migration so it only runs once.

CREATE TABLE IF NOT EXISTS specialty (
    specialty_id      BIGINT NOT NULL AUTO_INCREMENT,
    specialty_name    VARCHAR(60) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (specialty_id),
    UNIQUE KEY uq_specialty_name (specialty_name)
) ENGINE=InnoDB;

-- copy the specialties that doctors and diseases already use
INSERT IGNORE INTO specialty (specialty_name)
    SELECT DISTINCT TRIM(specialization) FROM doctor_profile WHERE TRIM(specialization) <> '';
INSERT IGNORE INTO specialty (specialty_name)
    SELECT DISTINCT TRIM(related_specialty) FROM disease WHERE TRIM(related_specialty) <> '';

ALTER TABLE doctor_profile
    ADD COLUMN specialty_id BIGINT NULL,
    ADD CONSTRAINT fk_doctor_specialty FOREIGN KEY (specialty_id) REFERENCES specialty(specialty_id);
UPDATE doctor_profile d JOIN specialty s ON s.specialty_name = TRIM(d.specialization)
    SET d.specialty_id = s.specialty_id WHERE d.specialty_id IS NULL;

ALTER TABLE disease
    ADD COLUMN specialty_id BIGINT NULL,
    ADD CONSTRAINT fk_disease_specialty FOREIGN KEY (specialty_id) REFERENCES specialty(specialty_id);
UPDATE disease d JOIN specialty s ON s.specialty_name = TRIM(d.related_specialty)
    SET d.specialty_id = s.specialty_id WHERE d.specialty_id IS NULL;

CREATE TABLE IF NOT EXISTS test_category (
    category_id       BIGINT NOT NULL AUTO_INCREMENT,
    category_name     VARCHAR(60) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (category_id),
    UNIQUE KEY uq_test_category_name (category_name)
) ENGINE=InnoDB;

INSERT IGNORE INTO test_category (category_name)
    SELECT DISTINCT TRIM(category) FROM lab_test WHERE TRIM(category) <> '';

ALTER TABLE lab_test
    ADD COLUMN category_id BIGINT NULL,
    ADD CONSTRAINT fk_test_category FOREIGN KEY (category_id) REFERENCES test_category(category_id);
UPDATE lab_test t JOIN test_category c ON c.category_name = TRIM(t.category)
    SET t.category_id = c.category_id WHERE t.category_id IS NULL;

-- the old text columns are kept (data safety) but are no longer read by the app
ALTER TABLE lab_test MODIFY category VARCHAR(40) NOT NULL DEFAULT '';

-- wider columns, as in the logical data design (only widening, no data loss)
ALTER TABLE user_account MODIFY full_name VARCHAR(100) NOT NULL;
ALTER TABLE user_account MODIFY email VARCHAR(150) NOT NULL;
