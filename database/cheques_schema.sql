-- Create database if not exists
CREATE DATABASE IF NOT EXISTS cheques_numeriques;
USE cheques_numeriques;

-- Create Compte table (Emitter account)
CREATE TABLE IF NOT EXISTS Compte (
    id INT PRIMARY KEY AUTO_INCREMENT,
    numero_compte VARCHAR(50) UNIQUE NOT NULL,
    nom_proprietaire VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    telephone VARCHAR(20),
    adresse TEXT,
    devise VARCHAR(3) DEFAULT 'TND',
    solde DECIMAL(15,2) DEFAULT 0,
    date_creation TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Create ChequeNumerique table (Digital Check)
CREATE TABLE IF NOT EXISTS ChequeNumerique (
    id INT PRIMARY KEY AUTO_INCREMENT,
    numero_cheque VARCHAR(50) UNIQUE NOT NULL,
    montant DECIMAL(10,2) NOT NULL,
    devise VARCHAR(3) DEFAULT 'TND',
    date_emission DATE NOT NULL,
    date_echeance DATE NOT NULL,
    beneficiaire_nom VARCHAR(100) NOT NULL,
    beneficiaire_compte VARCHAR(50) NOT NULL,
    emetteur_id INT NOT NULL,
    statut ENUM('BROUILLON', 'EN_ATTENTE', 'CONFIRME', 'ENCAISSE', 'ANNULE') DEFAULT 'BROUILLON',
    signature_numerique TEXT,
    date_creation TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (emetteur_id) REFERENCES Compte(id) ON DELETE CASCADE,
    INDEX idx_emetteur (emetteur_id),
    INDEX idx_statut (statut),
    INDEX idx_date_emission (date_emission)
);

-- Create ConfirmationCheque table (Check Confirmation)
CREATE TABLE IF NOT EXISTS ConfirmationCheque (
    id INT PRIMARY KEY AUTO_INCREMENT,
    cheque_id INT NOT NULL,
    code_confirmation VARCHAR(6) NOT NULL,
    methode_confirmation ENUM('SMS', 'EMAIL', 'AUTHENTICATOR') DEFAULT 'EMAIL',
    tentatives INT DEFAULT 0,
    date_envoi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    date_confirmation TIMESTAMP NULL,
    ip_address VARCHAR(45),
    statut ENUM('EN_ATTENTE', 'CONFIRME', 'EXPIRE', 'ECHOUE') DEFAULT 'EN_ATTENTE',
    FOREIGN KEY (cheque_id) REFERENCES ChequeNumerique(id) ON DELETE CASCADE,
    INDEX idx_cheque (cheque_id),
    INDEX idx_statut (statut)
);

-- Create AuditLog table for transaction logging
CREATE TABLE IF NOT EXISTS AuditLog (
    id INT PRIMARY KEY AUTO_INCREMENT,
    cheque_id INT,
    utilisateur_id INT,
    action VARCHAR(100) NOT NULL,
    details TEXT,
    ip_address VARCHAR(45),
    date_action TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (cheque_id) REFERENCES ChequeNumerique(id) ON DELETE SET NULL,
    FOREIGN KEY (utilisateur_id) REFERENCES Compte(id) ON DELETE SET NULL,
    INDEX idx_cheque (cheque_id),
    INDEX idx_date (date_action)
);

-- Insert sample account for testing
INSERT INTO Compte (numero_compte, nom_proprietaire, email, telephone, adresse, devise, solde) 
VALUES ('1001', 'Ahmed Ben Ali', 'ahmed@example.com', '+216 98 123 456', 'Tunis, Tunisia', 'TND', 50000);
