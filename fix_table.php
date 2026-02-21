<?php
$mysqli = new mysqli("localhost", "root", "", "esprit_wallet");
if ($mysqli->connect_error) {
    die("Connection failed: " . $mysqli->connect_error);
}

$sql = "CREATE TABLE IF NOT EXISTS cheques (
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
) ENGINE=InnoDB;";

if ($mysqli->query($sql)) {
    echo "Table 'cheques' created successfully!\n";
}
else {
    echo "Error creating table: " . $mysqli->error . "\n";
}
$mysqli->close();
?>
