package com.espritwallet.security;

import com.espritwallet.model.Cheque;
import java.util.List;

public class FraudChecker {

    /**
     * Checks for suspicious patterns.
     * Example: Multiple cheques in 5 minutes, large amount detection.
     */
    public boolean isSuspicious(Cheque cheque, List<Cheque> recentCheques) {
        // 1. Large amount detection
        if (cheque.getAmount() > 10000) {
            return true; 
        }

        // 2. Frequency check (Example: > 3 cheques in last 5 mins)
        // This would require timestamps which we have in createdAt
        long count = recentCheques.stream()
            .filter(c -> c.getCreatedAt() != null && c.getCreatedAt().isAfter(java.time.LocalDateTime.now().minusMinutes(5)))
            .count();
        
        if (count >= 3) {
            return true;
        }

        // 3. Cross-bank suspicious pattern (Example: multiple banks in short time)
        long bankCount = recentCheques.stream()
            .map(Cheque::getReceiverBankId)
            .distinct()
            .count();
        
        if (bankCount > 2) {
            return true;
        }

        return false;
    }
}
