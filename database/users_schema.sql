-- ============================================================
-- ESPRIT WALLET v2 – Gestion des Comptes
-- Database creation script (MySQL / XAMPP)
-- Includes: users (with roles, 2FA), otp_codes, accounts
-- ============================================================

CREATE DATABASE IF NOT EXISTS esprit_wallet
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE esprit_wallet;

-- ----------------------------------------------------------
-- TABLE: users
-- ----------------------------------------------------------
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
    created_at         DATETIME       DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- TABLE: otp_codes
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
-- TABLE: accounts
-- ----------------------------------------------------------
CREATE TABLE accounts (
    id_account     INT            AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(20)    NOT NULL UNIQUE,
    balance        DECIMAL(15,2)  NOT NULL DEFAULT 0.00,
    account_type   VARCHAR(50)    NOT NULL,
    status         VARCHAR(30)    NOT NULL DEFAULT 'Active',
    id_user        INT            NOT NULL,
    CONSTRAINT fk_accounts_user
        FOREIGN KEY (id_user) REFERENCES users(id_user)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- SAMPLE DATA
-- password_hash for all = 'Esprit2026!' (plain text stored for demo)
-- ----------------------------------------------------------
INSERT INTO users (first_name, last_name, email, password_hash, phone, role, email_verified, account_status) VALUES
('Admin', 'ESPRIT',    'admin@esprit.tn',   'Esprit2026!', '+21612345678', 'ADMIN', TRUE,  'ACTIVE'),
('Ahmed', 'Ben Ali',   'ahmed@esprit.tn',   'Esprit2026!', '+21698765432', 'USER',  TRUE,  'ACTIVE'),
('Sarra', 'Trabelsi',  'sarra@esprit.tn',   'Esprit2026!', '+21655443322', 'USER',  TRUE,  'ACTIVE'),
('Mohamed', 'Gharbi',  'mohamed@esprit.tn', 'Esprit2026!', '+21611223344', 'USER',  FALSE, 'ACTIVE');

INSERT INTO accounts (account_number, balance, account_type, status, id_user) VALUES
('EW-20260001', 15000.00, 'Épargne',  'Active',  2),
('EW-20260002',  3200.50, 'Courant',  'Active',  2),
('EW-20260003', 87000.00, 'Épargne',  'Active',  3),
('EW-20260004',   500.00, 'Courant',  'Bloqué',  4);
