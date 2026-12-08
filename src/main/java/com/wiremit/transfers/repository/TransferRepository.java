package com.wiremit.transfers.repository;

import com.wiremit.transfers.dto.TransferResponse;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class TransferRepository {

    private final JdbcClient jdbcClient;

    private static final RowMapper<TransferResponse> TRANSFER_ROW_MAPPER = (rs, rowNum) ->
            new TransferResponse(
                    rs.getLong("id"),
                    rs.getLong("customer_id"),
                    rs.getLong("recipient_id"),
                    rs.getBigDecimal("amount"),
                    rs.getBigDecimal("fee"),
                    rs.getBigDecimal("total"),
                    rs.getString("status"),
                    rs.getObject("created_at", OffsetDateTime.class)
            );

    public TransferRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public boolean pingDatabase() {
        Integer result = jdbcClient.sql("SELECT 1")
                .query(Integer.class)
                .single();
        return result != null && result == 1;
    }

    public boolean customerExists(Long customerId) {
        Integer count = jdbcClient.sql("SELECT COUNT(*) FROM customers WHERE id = :id")
                .param("id", customerId)
                .query(Integer.class)
                .single();
        return count != null && count > 0;
    }

    public boolean recipientBelongsToCustomer(Long recipientId, Long customerId) {
        Integer count = jdbcClient.sql(
                        "SELECT COUNT(*) FROM recipients WHERE id = :recipientId AND customer_id = :customerId")
                .param("recipientId", recipientId)
                .param("customerId", customerId)
                .query(Integer.class)
                .single();
        return count != null && count > 0;
    }

    public TransferResponse insertTransfer(
            Long customerId,
            Long recipientId,
            BigDecimal amount,
            BigDecimal fee,
            BigDecimal total
    ) {
        return jdbcClient.sql("""
                        INSERT INTO transfers (customer_id, recipient_id, amount, fee, total, status)
                        VALUES (:customerId, :recipientId, :amount, :fee, :total, 'PENDING')
                        RETURNING id, customer_id, recipient_id, amount, fee, total, status, created_at
                        """)
                .param("customerId", customerId)
                .param("recipientId", recipientId)
                .param("amount", amount)
                .param("fee", fee)
                .param("total", total)
                .query(TRANSFER_ROW_MAPPER)
                .single();
    }

    public Optional<TransferResponse> findById(Long id) {
        return jdbcClient.sql("""
                        SELECT id, customer_id, recipient_id, amount, fee, total, status, created_at
                        FROM transfers
                        WHERE id = :id
                        """)
                .param("id", id)
                .query(TRANSFER_ROW_MAPPER)
                .optional();
    }

    public Optional<TransferResponse> cancelPendingTransfer(Long id) {
        return jdbcClient.sql("""
                        UPDATE transfers
                        SET status = 'CANCELLED'
                        WHERE id = :id AND status = 'PENDING'
                        RETURNING id, customer_id, recipient_id, amount, fee, total, status, created_at
                        """)
                .param("id", id)
                .query(TRANSFER_ROW_MAPPER)
                .optional();
    }

    public List<TransferResponse> findByCustomerId(Long customerId, String statusFilter) {
        if (statusFilter != null && !statusFilter.isBlank()) {
            return jdbcClient.sql("""
                            SELECT id, customer_id, recipient_id, amount, fee, total, status, created_at
                            FROM transfers
                            WHERE customer_id = :customerId AND status = :status
                            ORDER BY created_at DESC, id DESC
                            """)
                    .param("customerId", customerId)
                    .param("status", statusFilter.trim().toUpperCase())
                    .query(TRANSFER_ROW_MAPPER)
                    .list();
        }

        return jdbcClient.sql("""
                        SELECT id, customer_id, recipient_id, amount, fee, total, status, created_at
                        FROM transfers
                        WHERE customer_id = :customerId
                        ORDER BY created_at DESC, id DESC
                        """)
                .param("customerId", customerId)
                .query(TRANSFER_ROW_MAPPER)
                .list();
    }
}