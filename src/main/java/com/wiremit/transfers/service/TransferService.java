package com.wiremit.transfers.service;

import com.wiremit.transfers.dto.CreateTransferRequest;
import com.wiremit.transfers.dto.TransferResponse;
import com.wiremit.transfers.exception.BadRequestException;
import com.wiremit.transfers.exception.ConflictException;
import com.wiremit.transfers.exception.NotFoundException;
import com.wiremit.transfers.repository.TransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

@Service
public class TransferService {

    private static final Set<String> VALID_STATUSES = Set.of("PENDING", "PAID", "FAILED", "CANCELLED");

    private final TransferRepository transferRepository;
    private final FeeCalculator feeCalculator;

    public TransferService(TransferRepository transferRepository, FeeCalculator feeCalculator) {
        this.transferRepository = transferRepository;
        this.feeCalculator = feeCalculator;
    }

    @Transactional
    public TransferResponse createTransfer(CreateTransferRequest request) {
        BigDecimal normalizedAmount = request.amount().setScale(2, RoundingMode.HALF_UP);

        // 1. Validate amount & calculate fee using Task 2 FeeCalculator
        BigDecimal fee = feeCalculator.calculateFee(normalizedAmount);
        BigDecimal total = normalizedAmount.add(fee);

        // 2. Check customer exists
        if (!transferRepository.customerExists(request.customerId())) {
            throw new BadRequestException("Customer with id " + request.customerId() + " does not exist");
        }

        // 3. Check recipient exists AND belongs to that customer
        if (!transferRepository.recipientBelongsToCustomer(request.recipientId(), request.customerId())) {
            throw new BadRequestException(
                    "Recipient " + request.recipientId() + " does not belong to customer " + request.customerId());
        }

        // 4. Persist as PENDING and return created record
        return transferRepository.insertTransfer(
                request.customerId(),
                request.recipientId(),
                normalizedAmount,
                fee,
                total
        );
    }

    public TransferResponse getTransfer(Long id) {
        return transferRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Transfer with id " + id + " not found"));
    }

    @Transactional
    public TransferResponse cancelTransfer(Long id) {
        return transferRepository.cancelPendingTransfer(id)
                .orElseGet(() -> {
                    TransferResponse existing = transferRepository.findById(id)
                            .orElseThrow(() -> new NotFoundException("Transfer with id " + id + " not found"));
                    throw new ConflictException(
                            "Transfer " + id + " cannot be cancelled because its status is " + existing.status());
                });
    }

    public List<TransferResponse> getCustomerTransfers(Long customerId, String status) {
        if (!transferRepository.customerExists(customerId)) {
            throw new NotFoundException("Customer with id " + customerId + " not found");
        }

        if (status != null && !status.isBlank()) {
            String normalizedStatus = status.trim().toUpperCase();
            if (!VALID_STATUSES.contains(normalizedStatus)) {
                throw new BadRequestException(
                        "Invalid status filter '" + status + "'. Allowed values: PENDING, PAID, FAILED, CANCELLED");
            }
        }

        return transferRepository.findByCustomerId(customerId, status);
    }
}