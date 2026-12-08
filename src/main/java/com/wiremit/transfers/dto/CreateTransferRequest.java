package com.wiremit.transfers.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateTransferRequest(
        @NotNull(message = "customerId is required")
        Long customerId,

        @NotNull(message = "recipientId is required")
        Long recipientId,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "10.00", message = "Amount must be at least USD 10.00")
        @DecimalMax(value = "1000.00", message = "Amount must not exceed USD 1,000.00")
        BigDecimal amount
) {
}