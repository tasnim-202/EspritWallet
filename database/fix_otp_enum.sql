-- SQL Fix for Forgot Password OTP purpose ENUM
USE esprit_wallet;

-- Add PASSWORD_RESET to the purpose ENUM in otp_codes table
ALTER TABLE otp_codes 
MODIFY COLUMN purpose ENUM('EMAIL_VERIFICATION', 'LOGIN_2FA', 'PASSWORD_RESET') NOT NULL;

-- Log the change
INSERT INTO otp_codes (id_user, code, purpose, expires_at, is_used)
VALUES (1, '000000', 'EMAIL_VERIFICATION', NOW(), 1); -- Dummy log entry to confirm access
DELETE FROM otp_codes WHERE code = '000000';
