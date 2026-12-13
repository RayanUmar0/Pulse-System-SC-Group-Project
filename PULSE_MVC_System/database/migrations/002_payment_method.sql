-- 002: payment methods become a lookup table, so an administrator can add one from the app
-- (Admin > Dropdown Lists) instead of changing Java code.
-- Safe on an existing database: only a new table is created and filled. Nothing is dropped.
-- Old payments keep the method text they were paid with (a receipt must not change later).

CREATE TABLE IF NOT EXISTS payment_method (
    method_id         BIGINT NOT NULL AUTO_INCREMENT,
    method_name       VARCHAR(20) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (method_id),
    UNIQUE KEY uq_payment_method_name (method_name)
) ENGINE=InnoDB;

-- the two demo wallets the app offered before (an administrator can add more in the app)
INSERT IGNORE INTO payment_method (method_name) VALUES ('EasyPaisa (demo)'), ('JazzCash (demo)');
