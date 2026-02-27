-- ============================================================
-- MIGRATION: Make IBAN and Bank ID mandatory for all users
-- ============================================================

USE esprit_wallet;

-- 1. Ensure "Esprit Bank" exists (ID 1)
INSERT IGNORE INTO banks (id, bank_name, bank_code, swift_code) 
VALUES (1, 'Esprit Bank', 'EB001', 'ESPRITTN');

-- 2. Update existing users who have NULL IBANs or Bank IDs
-- Using a dummy but valid format IBAN for existing users without one
UPDATE users 
SET bank_id = 1 
WHERE bank_id IS NULL;

UPDATE users 
SET iban = CONCAT('TN5900100', LPAD(id_user, 15, '0')) 
WHERE iban IS NULL OR iban = '';

-- 3. Alter table to enforce NOT NULL constraints
ALTER TABLE users 
MODIFY bank_id INT NOT NULL DEFAULT 1,
MODIFY iban VARCHAR(34) NOT NULL;

-- 4. Verify
DESCRIBE users;
