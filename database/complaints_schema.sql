-- ----------------------------------------------------------
-- 9. COMPLAINTS (Gestion des Réclamations)
-- ----------------------------------------------------------
DROP TABLE IF EXISTS complaint_attachments;
DROP TABLE IF EXISTS complaint_responses;
DROP TABLE IF EXISTS complaints;

CREATE TABLE complaints (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    category ENUM('Cheque', 'Transfer', 'Account', 'Other') NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    status ENUM('PENDING', 'IN_REVIEW', 'RESOLVED', 'REJECTED') DEFAULT 'PENDING',
    priority ENUM('LOW', 'MEDIUM', 'HIGH') DEFAULT 'MEDIUM',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaint_user
        FOREIGN KEY (user_id) REFERENCES users(id_user)
        ON DELETE CASCADE,
    INDEX idx_complaint_user (user_id),
    INDEX idx_complaint_status (status)
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 10. COMPLAINT RESPONSES (Chat / Status Updates)
-- ----------------------------------------------------------
CREATE TABLE complaint_responses (
    id INT AUTO_INCREMENT PRIMARY KEY,
    complaint_id INT NOT NULL,
    responder_id INT NOT NULL, -- Admin (or user if replying)
    message TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_response_complaint
        FOREIGN KEY (complaint_id) REFERENCES complaints(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_response_responder
        FOREIGN KEY (responder_id) REFERENCES users(id_user)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------
-- 11. COMPLAINT ATTACHMENTS (File artifacts)
-- ----------------------------------------------------------
CREATE TABLE complaint_attachments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    complaint_id INT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL, -- Relative path or URL
    uploaded_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attachment_complaint
        FOREIGN KEY (complaint_id) REFERENCES complaints(id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Sample Data (assuming users 2, 3 exist from main script)
INSERT INTO complaints (user_id, category, title, description, status, priority) VALUES
(2, 'Cheque', 'Problème avec mon chèque #CHQ-123', 'Le chèque a été rejeté sans raison apparente.', 'PENDING', 'HIGH'),
(3, 'Transfer', 'Virement non reçu', 'J\'ai effectué un virement hier et il n\'apparaît pas.', 'IN_REVIEW', 'MEDIUM');
