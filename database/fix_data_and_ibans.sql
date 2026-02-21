-- ============================================================
-- FIX: Update IBANs to standard 24 chars and sync accounts
-- ============================================================

USE esprit_wallet;

-- 1. Ensure "Esprit Bank" is ID 1 for consistency
UPDATE banks SET id = 1 WHERE bank_name = 'Esprit Bank';

-- 2. Update users with valid 24-character IBANs
-- Format: TN59 [BankCode 3] [Branch 3] [Account 13] [Key 2]
-- Ahmed (User 2)
UPDATE users SET 
    bank_id = 1, 
    iban = 'TN5900100100000000000201', 
    balance = 15000.00 
WHERE id_user = 2;

-- Sarra (User 3)
UPDATE users SET 
    bank_id = 1, 
    iban = 'TN5900100100000000000301', 
    balance = 3200.50 
WHERE id_user = 3;

-- Admin (User 1)
UPDATE users SET 
    bank_id = 1, 
    iban = 'TN5900100100000000000101', 
    balance = 1000000.00 
WHERE id_user = 1;

-- Mohamed (User 4)
UPDATE users SET 
    bank_id = 1, 
    iban = 'TN5900100100000000000401', 
    balance = 500.00 
WHERE id_user = 4;

-- 3. Ensure all these users have AT LEAST ONE account in the 'accounts' table
-- to ensure AccountDAO.getTotalBalance() works correctly for them.
INSERT IGNORE INTO accounts (account_number, balance, account_type, status, id_user) VALUES
('ACC-USR1-MAIN', 1000000.00, 'Courant', 'Active', 1),
('ACC-USR2-MAIN', 15000.00,   'Courant', 'Active', 2),
('ACC-USR3-MAIN', 3200.50,    'Courant', 'Active', 3),
('ACC-USR4-MAIN', 500.00,     'Courant', 'Active', 4);

-- 4. Re-sync balances (just in case)
UPDATE accounts a JOIN users u ON a.id_user = u.id_user 
SET a.balance = u.balance 
WHERE a.account_number LIKE 'ACC-%-MAIN';

-- 5. Final check
SELECT id_user, first_name, iban, balance FROM users;
SELECT * FROM accounts;
