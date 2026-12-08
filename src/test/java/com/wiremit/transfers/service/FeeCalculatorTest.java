package com.wiremit.transfers.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeCalculatorTest {

    private final FeeCalculator feeCalculator = new FeeCalculator();

    @ParameterizedTest(name = "Amount USD {0} should incur fee USD {1}")
    @CsvSource({
            "10.00,   2.00",
            "50.00,   2.00",
            "66.67,   2.00",
            "100.00,  3.00",
            "1000.00, 30.00"
    })
    void calculatesExpectedFeesForBriefCases(String amountStr, String expectedFeeStr) {
        BigDecimal amount = new BigDecimal(amountStr);
        BigDecimal expectedFee = new BigDecimal(expectedFeeStr);

        BigDecimal actualFee = feeCalculator.calculateFee(amount);

        assertEquals(expectedFee, actualFee);
    }

    @Test
    void rejectsAmountsOutsideAllowedRange() {
        assertThrows(IllegalArgumentException.class,
                () -> feeCalculator.calculateFee(new BigDecimal("9.99")));
        assertThrows(IllegalArgumentException.class,
                () -> feeCalculator.calculateFee(new BigDecimal("1000.01")));
        assertThrows(IllegalArgumentException.class,
                () -> feeCalculator.calculateFee(null));
    }
}