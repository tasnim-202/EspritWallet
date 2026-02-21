-- Migration for Digital Cheque Redemption System
USE esprit_wallet;

CREATE TABLE IF NOT EXISTS digital_cheques (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    cheque_number     VARCHAR(50) UNIQUE NOT NULL,
    sender_id         INT NOT NULL,
    receiver_id       INT NULL,         -- For Wallet-to-Wallet
    receiver_iban     VARCHAR(34) NULL,  -- For Wallet-to-Bank
    amount            DECIMAL(15,2) NOT NULL,
    secure_token      VARCHAR(12) NOT NULL,
    status            ENUM('ISSUED', 'REDEEMED', 'EXPIRED', 'CANCELLED', 'PENDING_BANK') DEFAULT 'ISSUED',
    expiration_date   DATE NOT NULL,
    failed_attempts   INT DEFAULT 0,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    redeemed_at       DATETIME NULL,
    CONSTRAINT fk_digital_sender FOREIGN KEY (sender_id) REFERENCES users(id_user) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS digital_cheque_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cheque_id INT,
    action VARCHAR(50),
    user_id INT,
    details TEXT,
    attempt_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_log_cheque FOREIGN KEY (cheque_id) REFERENCES digital_cheques(id) ON DELETE CASCADE
) ENGINE=InnoDB;
