package com.wiremit.transfers.controller;

import com.wiremit.transfers.repository.TransferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final TransferRepository transferRepository;

    public HealthController(TransferRepository transferRepository) {
        this.transferRepository = transferRepository;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        try {
            if (transferRepository.pingDatabase()) {
                return ResponseEntity.ok(Map.of("status", "ok"));
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("status", "error", "message", "Database check returned unexpected result"));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("status", "error", "message", "Database unreachable"));
        }
    }
}
