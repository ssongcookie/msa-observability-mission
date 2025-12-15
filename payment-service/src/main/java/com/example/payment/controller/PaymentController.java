package com.example.payment.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Random;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final RestTemplate restTemplate;
    private final Random random = new Random();

    @Value("${inventory.service.url}")
    private String inventoryServiceUrl;

    @PostMapping("/process")
    public ResponseEntity<PaymentResponse> processPayment(@RequestBody PaymentRequest request) {
        String paymentId = UUID.randomUUID().toString();
        
        log.info("Payment processing started - PaymentId: {}, OrderId: {}",
                 paymentId, request.getOrderId());

        try {
            // 함정 1: 간헐적 지연 (30% 확률로 3초 지연)
            if (random.nextInt(100) < 30) {
                log.warn("SLOW PAYMENT PROCESSING - PaymentId: {}, Sleeping 3 seconds...", paymentId);
                Thread.sleep(3000);
            }

            // 함정 2: 랜덤 에러 (10% 확률로 에러 발생)
            if (random.nextInt(100) < 10) {
                log.error("PAYMENT GATEWAY TIMEOUT - PaymentId: {}", paymentId);
                throw new RuntimeException("Payment gateway timeout - External payment API not responding");
            }

            // Inventory Service 호출
            log.info("Calling Inventory Service - PaymentId: {}", paymentId);
            
            String inventoryUrl = inventoryServiceUrl + "/api/inventory/check";
            InventoryRequest inventoryRequest = new InventoryRequest(request.getProductId(), request.getQuantity());
            
            ResponseEntity<InventoryResponse> inventoryResponse = restTemplate.postForEntity(
                inventoryUrl, 
                inventoryRequest, 
                InventoryResponse.class
            );

            log.info("Payment completed - PaymentId: {}", paymentId);
            
            return ResponseEntity.ok(new PaymentResponse(paymentId, "SUCCESS"));

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Payment interrupted - PaymentId: {}", paymentId);
            return ResponseEntity.status(500).body(new PaymentResponse(paymentId, "FAILED"));
        } catch (Exception e) {
            log.error("Payment failed - PaymentId: {}, Error: {}", paymentId, e.getMessage());
            throw new RuntimeException("Payment processing failed: " + e.getMessage());
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Payment Service is healthy!");
    }

    // DTOs
    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    static class PaymentRequest {
        private String orderId;
        private String productId;
        private Integer quantity;
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    static class PaymentResponse {
        private String paymentId;
        private String status;
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    static class InventoryRequest {
        private String productId;
        private Integer quantity;
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    static class InventoryResponse {
        private boolean available;
        private String message;
    }
}
