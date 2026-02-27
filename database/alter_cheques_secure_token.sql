-- ============================================================
-- ALTER cheques table: Add secure_token + failed_attempts
-- Run this on your existing database to enable secure redemption
-- ============================================================

-- 1. Add secure_token column
ALTER TABLE cheques
  ADD COLUMN secure_token    VARCHAR(12) DEFAULT NULL AFTER clearing_reference;

-- 2. Add failed_attempts counter
ALTER TABLE cheques
  ADD COLUMN failed_attempts INT DEFAULT 0 AFTER secure_token;

-- 3. Ensure REDEEMED is in the status enum
ALTER TABLE cheques
  MODIFY COLUMN status ENUM('PENDING','VALIDATED','REJECTED','CANCELLED','EXPIRED','REDEEMED') DEFAULT 'PENDING';
