package com.wiremit.transfers.controller;

import com.wiremit.transfers.dto.CreateTransferRequest;
import com.wiremit.transfers.dto.TransferResponse;
import com.wiremit.transfers.exception.BadRequestException;
import com.wiremit.transfers.exception.ConflictException;
import com.wiremit.transfers.exception.NotFoundException;
import com.wiremit.transfers.repository.TransferRepository;
import com.wiremit.transfers.service.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({TransferController.class, HealthController.class})
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferService transferService;

    @MockitoBean
    private TransferRepository transferRepository;

    @Test
    void healthReturnsOkWhenDatabaseIsReachable() throws Exception {
        when(transferRepository.pingDatabase()).thenReturn(true);

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void createTransferReturns201WhenValid() throws Exception {
        TransferResponse mockResponse = new TransferResponse(
                12L, 1L, 1L,
                new BigDecimal("100.00"),
                new BigDecimal("3.00"),
                new BigDecimal("103.00"),
                "PENDING",
                OffsetDateTime.now()
        );
        when(transferService.createTransfer(any(CreateTransferRequest.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 1,
                                  "amount": 100.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.fee").value(3.00))
                .andExpect(jsonPath("$.total").value(103.00))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createTransferReturns400WhenAmountBelowMinimum() throws Exception {
        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 1,
                                  "amount": 5.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createTransferReturns400WhenRecipientDoesNotBelongToCustomer() throws Exception {
        when(transferService.createTransfer(any(CreateTransferRequest.class)))
                .thenThrow(new BadRequestException("Recipient 3 does not belong to customer 1"));

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 3,
                                  "amount": 50.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Recipient 3 does not belong to customer 1"));
    }

    @Test
    void getTransferReturns404WhenNotFound() throws Exception {
        when(transferService.getTransfer(999L))
                .thenThrow(new NotFoundException("Transfer with id 999 not found"));

        mockMvc.perform(get("/transfers/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelTransferReturns409WhenNotPending() throws Exception {
        when(transferService.cancelTransfer(1L))
                .thenThrow(new ConflictException("Transfer 1 cannot be cancelled because its status is PAID"));

        mockMvc.perform(patch("/transfers/1/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Transfer 1 cannot be cancelled because its status is PAID"));
    }

    @Test
    void listCustomerTransfersSupportsStatusFilter() throws Exception {
        TransferResponse pendingTransfer = new TransferResponse(
                3L, 1L, 1L,
                new BigDecimal("50.00"),
                new BigDecimal("2.00"),
                new BigDecimal("52.00"),
                "PENDING",
                OffsetDateTime.now()
        );
        when(transferService.getCustomerTransfers(1L, "PENDING")).thenReturn(List.of(pendingTransfer));

        mockMvc.perform(get("/customers/1/transfers").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }
}