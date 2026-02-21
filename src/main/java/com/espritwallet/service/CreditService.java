package com.espritwallet.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Service for credit calculations and business logic.
 */
public class CreditService {

    /**
     * Total = Amount + (Amount * InterestRate/100 * Duration/12)
     */
    public BigDecimal calculateTotal(BigDecimal amount, BigDecimal ratePct, int months) {
        if (amount == null || ratePct == null || months <= 0) return BigDecimal.ZERO;
        
        BigDecimal interest = amount
                .multiply(ratePct.divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP))
                .multiply(new BigDecimal(months))
                .divide(new BigDecimal("12"), 10, RoundingMode.HALF_UP);
        
        return amount.add(interest).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Monthly Payment = Total / Duration
     */
    public BigDecimal calculateMonthly(BigDecimal total, int months) {
        if (total == null || months <= 0) return BigDecimal.ZERO;
        return total.divide(new BigDecimal(months), 2, RoundingMode.HALF_UP);
    }

    /**
     * Eligibility Check (Optional Smart Feature)
     * Limit based on user revenue (40% max debt ratio)
     */
    public boolean isEligible(double monthlyRevenue, BigDecimal monthlyPayment) {
        if (monthlyRevenue <= 0) return false;
        BigDecimal revenue = new BigDecimal(monthlyRevenue);
        BigDecimal limit = revenue.multiply(new BigDecimal("0.40"));
        return monthlyPayment.compareTo(limit) <= 0;
    }
}
