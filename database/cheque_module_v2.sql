-- ============================================================
-- ESPRIT WALLET – Interbank Digital Cheque Module
-- ============================================================

USE esprit_wallet;

-- 1. BANKS TABLE
CREATE TABLE IF NOT EXISTS banks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    bank_name VARCHAR(100) NOT NULL,
    bank_code VARCHAR(10) NOT NULL UNIQUE,
    swift_code VARCHAR(11) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- 2. UPDATE USERS TABLE
-- Adding columns for interbank support and module requirements
ALTER TABLE users ADD COLUMN bank_id INT DEFAULT NULL;
ALTER TABLE users ADD COLUMN iban VARCHAR(34) DEFAULT NULL;
ALTER TABLE users ADD COLUMN balance DECIMAL(15,2) DEFAULT 0.00;

-- Optional: If iban needs to be unique (recommended for real systems)
-- ALTER TABLE users ADD UNIQUE (iban);

-- 3. CHEQUES TABLE
DROP TABLE IF EXISTS cheques;
CREATE TABLE cheques (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cheque_number VARCHAR(50) NOT NULL UNIQUE,
    sender_id INT NOT NULL,
    receiver_iban VARCHAR(34) NOT NULL,
    receiver_bank_id INT NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    issue_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    status ENUM('PENDING', 'VALIDATED', 'REJECTED', 'CANCELLED', 'EXPIRED') DEFAULT 'PENDING',
    clearing_status ENUM('INTERNAL', 'PENDING_CLEARING', 'CLEARED', 'FAILED') DEFAULT 'INTERNAL',
    validation_date DATETIME DEFAULT NULL,
    admin_id INT DEFAULT NULL,
    clearing_reference VARCHAR(100) DEFAULT NULL,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cheque_sender FOREIGN KEY (sender_id) REFERENCES users(id_user) ON DELETE CASCADE,
    CONSTRAINT fk_cheque_bank FOREIGN KEY (receiver_bank_id) REFERENCES banks(id) ON DELETE CASCADE,
    CONSTRAINT fk_cheque_admin FOREIGN KEY (admin_id) REFERENCES users(id_user) ON DELETE SET NULL,
    INDEX idx_cheque_number (cheque_number),
    INDEX idx_cheque_status (status)
) ENGINE=InnoDB;

-- 4. SEED DATA
INSERT INTO banks (bank_name, bank_code, swift_code) VALUES 
('Esprit Bank', 'EB001', 'ESPRITTN'),
('Biat', 'BI002', 'BIATTN'),
('Amen Bank', 'AB003', 'AMENTN');

-- Update sample users
UPDATE users SET bank_id = 1, iban = 'TN59001000000000001', balance = 15000.00 WHERE id_user = 2; -- Ahmed
UPDATE users SET bank_id = 1, iban = 'TN59001000000000002', balance = 3200.50 WHERE id_user = 3;  -- Sarra
UPDATE users SET bank_id = 1, iban = 'TN59001000000000000', balance = 1000000.00 WHERE id_user = 1; -- Admin
