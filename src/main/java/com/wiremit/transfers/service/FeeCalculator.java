package com.wiremit.transfers.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class FeeCalculator {

    private static final BigDecimal FEE_RATE = new BigDecimal("0.03");
    private static final BigDecimal MINIMUM_FEE = new BigDecimal("2.00");
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("10.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000.00");

    /**
     * Calculates the Wiremit transfer fee:
     * 3% of the transfer amount, rounded to 2 decimal places (HALF_UP),
     * with a minimum fee of USD 2.00.
     */
    public BigDecimal calculateFee(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount must not be null");
        }
        if (amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Amount must be between USD 10.00 and USD 1,000.00");
        }

        BigDecimal percentageFee = amount
                .multiply(FEE_RATE)
                .setScale(2, RoundingMode.HALF_UP);

        return percentageFee.max(MINIMUM_FEE);
    }
}