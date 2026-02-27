-- ============================================================
-- ESPRIT WALLET v3 – Unified Database
-- All modules: Users, Accounts, Cards, Transactions,
--              Cheques, Credits, Echeances, Paiements, Retards
-- For MySQL / XAMPP – phpMyAdmin
-- ============================================================

CREATE DATABASE IF NOT EXISTS esprit_wallet
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE esprit_wallet;

SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------
-- 1. USERS
-- ----------------------------------------------------------
DROP TABLE IF EXISTS retard;
DROP TABLE IF EXISTS paiement;
DROP TABLE IF EXISTS echeance;
DROP TABLE IF EXISTS credits;
DROP TABLE IF EXISTS dossier_client;
DROP TABLE IF EXISTS cheque_confirmations;
DROP TABLE IF EXISTS cheques;
DROP TABLE IF EXISTS banks;
DROP TABLE IF EXISTS money_transactions;
DROP TABLE IF EXISTS cards;
DROP TABLE IF EXISTS accounts;
DROP TABLE IF EXISTS otp_codes;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id_user            INT            AUTO_INCREMENT PRIMARY KEY,
    first_name         VARCHAR(100)   NOT NULL,
    last_name          VARCHAR(100)   NOT NULL,
    email              VARCHAR(255)   NOT NULL UNIQUE,
    password_hash      VARCHAR(255)   NOT NULL,
    phone              VARCHAR(20)    DEFAULT NULL,
    role               ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
    profile_image      VARCHAR(500)   DEFAULT NULL,
    email_verified     BOOLEAN        NOT NULL DEFAULT FALSE,
    two_factor_enabled BOOLEAN        NOT NULL DEFAULT FALSE,
    account_status     ENUM('ACTIVE','SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    revenu             DOUBLE         DEFAULT 0,
    bank_id            INT            DEFAULT NULL,
    iban               VARCHAR(34)    DEFAULT NULL,
    balance            DECIMAL(15,2)  DEFAULT 0.00,
    created_at         DATETIME       DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 1b. BANKS (for interbank cheque module)
-- ----------------------------------------------------------
CREATE TABLE banks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    bank_name VARCHAR(100) NOT NULL,
    bank_code VARCHAR(10) NOT NULL UNIQUE,
    swift_code VARCHAR(11) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 2. OTP CODES
-- ----------------------------------------------------------
CREATE TABLE otp_codes (
    id_otp     INT            AUTO_INCREMENT PRIMARY KEY,
    id_user    INT            NOT NULL,
    code       VARCHAR(10)    NOT NULL,
    purpose    ENUM('EMAIL_VERIFICATION','LOGIN_2FA') NOT NULL,
    expires_at DATETIME       NOT NULL,
    is_used    BOOLEAN        NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_otp_user
        FOREIGN KEY (id_user) REFERENCES users(id_user)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 3. ACCOUNTS
-- ----------------------------------------------------------
CREATE TABLE accounts (
    id_account     INT            AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(50)    NOT NULL UNIQUE,
    balance        DECIMAL(15,2)  NOT NULL DEFAULT 0.00,
    account_type   VARCHAR(50)    NOT NULL,
    status         VARCHAR(30)    NOT NULL DEFAULT 'Active',
    id_user        INT            NOT NULL,
    created_at     DATETIME       DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_accounts_user
        FOREIGN KEY (id_user) REFERENCES users(id_user)
        ON DELETE CASCADE,
    INDEX idx_accounts_user (id_user)
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 4. CARDS (Transactions module)
-- ----------------------------------------------------------
CREATE TABLE cards (
    id             BIGINT         AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT         NOT NULL,
    card_number    VARCHAR(20)    NOT NULL UNIQUE,
    card_type      VARCHAR(20)    NOT NULL,
    secret_code    VARCHAR(10)    NOT NULL,
    status         VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    expires_at     DATETIME       NOT NULL,
    limit_amount   DECIMAL(15,2)  NOT NULL DEFAULT 0.00,
    balance        DECIMAL(15,2)  NOT NULL DEFAULT 0.00,
    label          VARCHAR(100)   DEFAULT NULL,
    created_at     DATETIME       DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_cards_user (user_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 5. MONEY TRANSACTIONS
-- ----------------------------------------------------------
CREATE TABLE money_transactions (
    id              BIGINT         AUTO_INCREMENT PRIMARY KEY,
    from_card_id    BIGINT         NOT NULL,
    to_card_number  VARCHAR(20)    NOT NULL,
    amount_dt       DECIMAL(15,2)  NOT NULL,
    status          VARCHAR(20)    NOT NULL DEFAULT 'SUCCESS',
    description     VARCHAR(255)   DEFAULT NULL,
    created_at      DATETIME       DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tx_from_card
        FOREIGN KEY (from_card_id) REFERENCES cards(id)
        ON DELETE CASCADE,
    INDEX idx_tx_from (from_card_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 6. CHEQUES (Digital Cheques module – Interbank)
-- ----------------------------------------------------------
CREATE TABLE cheques (
    id                  INT            AUTO_INCREMENT PRIMARY KEY,
    cheque_number       VARCHAR(50)    NOT NULL UNIQUE,
    sender_id           INT            NOT NULL,
    receiver_iban       VARCHAR(34)    NOT NULL,
    receiver_bank_id    INT            NOT NULL,
    amount              DECIMAL(15,2)  NOT NULL,
    issue_date          DATE           NOT NULL,
    expiry_date         DATE           NOT NULL,
    status              ENUM('PENDING','VALIDATED','REJECTED','CANCELLED','EXPIRED','REDEEMED') DEFAULT 'PENDING',
    clearing_status     ENUM('INTERNAL','PENDING_CLEARING','CLEARED','FAILED') DEFAULT 'INTERNAL',
    validation_date     DATETIME       DEFAULT NULL,
    admin_id            INT            DEFAULT NULL,
    clearing_reference  VARCHAR(100)   DEFAULT NULL,
    secure_token        VARCHAR(12)    DEFAULT NULL,
    failed_attempts     INT            DEFAULT 0,
    description         TEXT,
    created_at          TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cheque_sender
        FOREIGN KEY (sender_id) REFERENCES users(id_user)
        ON DELETE CASCADE,
    CONSTRAINT fk_cheque_bank
        FOREIGN KEY (receiver_bank_id) REFERENCES banks(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_cheque_admin
        FOREIGN KEY (admin_id) REFERENCES users(id_user)
        ON DELETE SET NULL,
    INDEX idx_cheque_number (cheque_number),
    INDEX idx_cheque_status (status)
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 7. CHEQUE CONFIRMATIONS
-- ----------------------------------------------------------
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

-- ----------------------------------------------------------
-- 8. CREDITS (Simplified Redesign)
-- ----------------------------------------------------------
CREATE TABLE credits (
    id              INT            AUTO_INCREMENT PRIMARY KEY,
    user_id         INT            NOT NULL,
    amount          DECIMAL(12,2)  NOT NULL,
    interest_rate   DECIMAL(5,2)   NOT NULL,
    duration_months INT            NOT NULL,
    monthly_payment DECIMAL(12,2),
    total_amount    DECIMAL(12,2),
    status          ENUM('PENDING','APPROVED','REJECTED','COMPLETED') DEFAULT 'PENDING',
    request_date    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    approval_date   TIMESTAMP      NULL,
    CONSTRAINT fk_credits_user
        FOREIGN KEY (user_id) REFERENCES users(id_user)
        ON DELETE CASCADE,
    INDEX idx_credits_user (user_id),
    INDEX idx_credits_status (status)
) ENGINE=InnoDB;


SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- SAMPLE DATA
-- ============================================================

-- Users (password = 'Esprit2026!' plain text for demo)
INSERT INTO users (first_name, last_name, email, password_hash, phone, role, email_verified, account_status, revenu) VALUES
('Admin',   'ESPRIT',    'admin@esprit.tn',   'Esprit2026!', '+21612345678', 'ADMIN', TRUE,  'ACTIVE', 5000),
('Ahmed',   'Ben Ali',   'ahmed@esprit.tn',   'Esprit2026!', '+21698765432', 'USER',  TRUE,  'ACTIVE', 3500),
('Sarra',   'Trabelsi',  'sarra@esprit.tn',   'Esprit2026!', '+21655443322', 'USER',  TRUE,  'ACTIVE', 4200),
('Mohamed', 'Gharbi',    'mohamed@esprit.tn', 'Esprit2026!', '+21611223344', 'USER',  FALSE, 'ACTIVE', 2800);

-- Accounts
INSERT INTO accounts (account_number, balance, account_type, status, id_user) VALUES
('EW-20260001', 15000.00, 'Épargne',       'Active', 2),
('EW-20260002',  3200.50, 'Courant',        'Active', 2),
('EW-20260003', 87000.00, 'Épargne',        'Active', 3),
('EW-20260004',   500.00, 'Courant',        'Bloqué', 4);

-- Banks
INSERT INTO banks (bank_name, bank_code, swift_code) VALUES 
('Esprit Bank', 'EB001', 'ESPRITTN'),
('Biat', 'BI002', 'BIATTN'),
('Amen Bank', 'AB003', 'AMENTN');

-- Update users with bank info
UPDATE users SET bank_id = 1, iban = 'TN59001000000000001', balance = 15000.00 WHERE id_user = 2;
UPDATE users SET bank_id = 1, iban = 'TN59001000000000002', balance = 3200.50 WHERE id_user = 3;
UPDATE users SET bank_id = 1, iban = 'TN59001000000000000', balance = 1000000.00 WHERE id_user = 1;

-- Sample cards
INSERT INTO cards (user_id, card_number, card_type, secret_code, status, expires_at, limit_amount, balance, label) VALUES
(2, '4539123456789012', 'VISA',       '1234', 'ACTIVE',  '2029-02-14 00:00:00', 5000.00, 5000.00, 'Shopping'),
(2, '5412345678901234', 'MASTERCARD', '5678', 'ACTIVE',  '2029-02-14 00:00:00', 10000.00, 10000.00, 'Voyage'),
(3, '4916123456789012', 'VISA',       '9012', 'ACTIVE',  '2029-02-14 00:00:00', 8000.00, 8000.00, 'Personnel');

-- Fin script
