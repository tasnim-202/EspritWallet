package com.espritwallet.security;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LoginAttemptTracker – Locks accounts after repeated failed login attempts.
 * Uses an in-memory map (resets on app restart).
 */
public class LoginAttemptTracker {

    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    /** email → attempt record */
    private static final ConcurrentHashMap<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

    /**
     * Record a failed login attempt for the given email.
     */
    public static void recordFailure(String email) {
        attempts.compute(email, (key, record) -> {
            if (record == null) {
                return new AttemptRecord(1, LocalDateTime.now());
            }
            // Reset if lock has expired
            if (record.lockedUntil != null && LocalDateTime.now().isAfter(record.lockedUntil)) {
                return new AttemptRecord(1, LocalDateTime.now());
            }
            record.count++;
            record.lastAttempt = LocalDateTime.now();
            if (record.count >= MAX_ATTEMPTS) {
                record.lockedUntil = LocalDateTime.now().plusMinutes(LOCK_MINUTES);
            }
            return record;
        });
    }

    /**
     * Check if the given email is currently locked out.
     */
    public static boolean isLocked(String email) {
        AttemptRecord record = attempts.get(email);
        if (record == null) return false;
        if (record.lockedUntil == null) return false;
        if (LocalDateTime.now().isAfter(record.lockedUntil)) {
            // Lock expired – reset
            attempts.remove(email);
            return false;
        }
        return true;
    }

    /**
     * Returns remaining lock time in minutes, or 0 if not locked.
     */
    public static long getRemainingLockMinutes(String email) {
        AttemptRecord record = attempts.get(email);
        if (record == null || record.lockedUntil == null) return 0;
        long minutes = java.time.Duration.between(LocalDateTime.now(), record.lockedUntil).toMinutes();
        return Math.max(0, minutes);
    }

    /**
     * Clear attempts on successful login.
     */
    public static void resetAttempts(String email) {
        attempts.remove(email);
    }

    /**
     * Returns remaining attempt count before lockout.
     */
    public static int getRemainingAttempts(String email) {
        AttemptRecord record = attempts.get(email);
        if (record == null) return MAX_ATTEMPTS;
        return Math.max(0, MAX_ATTEMPTS - record.count);
    }

    // ── Inner class ─────────────────────────────────────────
    private static class AttemptRecord {
        int count;
        LocalDateTime lastAttempt;
        LocalDateTime lockedUntil;

        AttemptRecord(int count, LocalDateTime lastAttempt) {
            this.count = count;
            this.lastAttempt = lastAttempt;
        }
    }
}
