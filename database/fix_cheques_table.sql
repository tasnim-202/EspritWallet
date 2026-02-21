-- ============================================================
-- FIX: Recreate cheques table with correct English columns
-- matching ChequeDAO.java expectations
-- Run this in phpMyAdmin on the esprit_wallet database
-- ============================================================

USE esprit_wallet;

SET FOREIGN_KEY_CHECKS = 0;

-- Drop old tables that depend on cheques
DROP TABLE IF EXISTS cheque_confirmations;
DROP TABLE IF EXISTS cheques;

-- Recreate cheques with English column names (matches ChequeDAO.java)
CREATE TABLE cheques (
    id                  INT            AUTO_INCREMENT PRIMARY KEY,
    cheque_number       VARCHAR(50)    NOT NULL UNIQUE,
    sender_id           INT            NOT NULL,
    receiver_iban       VARCHAR(34)    NOT NULL,
    receiver_bank_id    INT            NOT NULL,
    amount              DECIMAL(15,2)  NOT NULL,
    issue_date          DATE           NOT NULL,
    expiry_date         DATE           NOT NULL,
    status              ENUM('PENDING', 'VALIDATED', 'REJECTED', 'CANCELLED', 'EXPIRED') DEFAULT 'PENDING',
    clearing_status     ENUM('INTERNAL', 'PENDING_CLEARING', 'CLEARED', 'FAILED') DEFAULT 'INTERNAL',
    validation_date     DATETIME       DEFAULT NULL,
    admin_id            INT            DEFAULT NULL,
    clearing_reference  VARCHAR(100)   DEFAULT NULL,
    description         TEXT,
    created_at          TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cheque_sender FOREIGN KEY (sender_id) REFERENCES users(id_user) ON DELETE CASCADE,
    CONSTRAINT fk_cheque_bank FOREIGN KEY (receiver_bank_id) REFERENCES banks(id) ON DELETE CASCADE,
    CONSTRAINT fk_cheque_admin FOREIGN KEY (admin_id) REFERENCES users(id_user) ON DELETE SET NULL,
    INDEX idx_cheque_number (cheque_number),
    INDEX idx_cheque_status (status)
) ENGINE=InnoDB;

-- Recreate cheque_confirmations (unchanged)
CREATE TABLE cheque_confirmations (
    id                   INT            AUTO_INCREMENT PRIMARY KEY,
    cheque_id            INT            NOT NULL,
    code_confirmation    VARCHAR(6)     NOT NULL,
    methode_confirmation ENUM('SMS','EMAIL','AUTHENTICATOR') DEFAULT 'EMAIL',
    tentatives           INT            DEFAULT 0,
    date_envoi           DATETIME       DEFAULT CURRENT_TIMESTAMP,
    date_confirmation    DATETIME       NULL,
    ip_address           VARCHAR(45),
    statut               ENUM('EN_ATTENTE','CONFIRME','EXPIRE','ECHOUE') DEFAULT 'EN_ATTENTE',
    CONSTRAINT fk_confirmation_cheque
        FOREIGN KEY (cheque_id) REFERENCES cheques(id)
        ON DELETE CASCADE,
    INDEX idx_conf_cheque (cheque_id)
) ENGINE=InnoDB;

-- Make sure banks table exists with seed data
CREATE TABLE IF NOT EXISTS banks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    bank_name VARCHAR(100) NOT NULL,
    bank_code VARCHAR(10) NOT NULL UNIQUE,
    swift_code VARCHAR(11) NOT NULL UNIQUE
) ENGINE=InnoDB;

INSERT IGNORE INTO banks (bank_name, bank_code, swift_code) VALUES 
('Esprit Bank', 'EB001', 'ESPRITTN'),
('Biat', 'BI002', 'BIATTN'),
('Amen Bank', 'AB003', 'AMENTN');

-- Ensure users have bank_id, iban, balance columns
ALTER TABLE users ADD COLUMN IF NOT EXISTS bank_id INT DEFAULT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS iban VARCHAR(34) DEFAULT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS balance DECIMAL(15,2) DEFAULT 0.00;

-- Update sample users with bank info
UPDATE users SET bank_id = 1, iban = 'TN59001000000000001', balance = 15000.00 WHERE id_user = 2;
UPDATE users SET bank_id = 1, iban = 'TN59001000000000002', balance = 3200.50 WHERE id_user = 3;
UPDATE users SET bank_id = 1, iban = 'TN59001000000000000', balance = 1000000.00 WHERE id_user = 1;

SET FOREIGN_KEY_CHECKS = 1;

-- Add sample cheques for testing
INSERT INTO cheques (cheque_number, sender_id, receiver_iban, receiver_bank_id, amount, issue_date, expiry_date, status, clearing_status, description) VALUES
('CHQ-2026-0001', 2, 'TN59001000000000002', 1, 500.00,  CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 'PENDING',  'INTERNAL',         'Loyer Février'),
('CHQ-2026-0002', 3, 'TN59001000000000001', 1, 1200.00, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 60 DAY), 'VALIDATED','INTERNAL',         'Remboursement prêt'),
('CHQ-2026-0003', 2, 'TN30002000000000005', 2, 350.75,  CURDATE(), DATE_ADD(CURDATE(), INTERVAL 15 DAY), 'PENDING',  'PENDING_CLEARING', 'Facture STEG'),
('CHQ-2026-0004', 3, 'TN40003000000000009', 3, 2000.00, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 90 DAY), 'REJECTED', 'FAILED',           'Achat matériel');

-- Verify the fix
SELECT 'cheques table columns:' AS info;
SHOW COLUMNS FROM cheques;
SELECT 'banks table data:' AS info;
SELECT * FROM banks;
