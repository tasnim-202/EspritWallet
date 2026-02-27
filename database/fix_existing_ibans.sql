-- ============================================================
-- FIX: Update ALL existing users with valid 24-char IBANs
-- ============================================================

USE esprit_wallet;

-- 1. Fix Bank ID if NULL or 0
UPDATE users 
SET bank_id = 1 
WHERE bank_id IS NULL OR bank_id = 0;

-- 2. Update IBANs that are NULL, empty, or too short (less than 24)
-- We'll use a unique IBAN for each user based on their ID
-- Format: TN59 (4) + Bank '01' (2) + Branch '001' (3) + Account (13 digits padding ID) + Key '26' (2)
UPDATE users 
SET iban = CONCAT('TN5901001', LPAD(id_user, 13, '0'), '26')
WHERE iban IS NULL OR iban = '' OR LENGTH(iban) < 24;

-- 3. Final check
SELECT id_user, email, iban, bank_id FROM users;
