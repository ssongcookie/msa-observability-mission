package com.example.order.controller;

import com.example.order.dto.OrderRequest;
import com.example.order.dto.OrderResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final RestTemplate restTemplate;

    @Value("${payment.service.url}")
    private String paymentServiceUrl;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@RequestBody OrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        
        log.info("Order received - OrderId: {}, ProductId: {}, Quantity: {}",
                 orderId, request.getProductId(), request.getQuantity());

        try {
            // Payment Service 호출
            log.info("Calling Payment Service for OrderId: {}", orderId);
            
            String paymentUrl = paymentServiceUrl + "/api/payments/process";
            PaymentRequest paymentRequest = new PaymentRequest(orderId, request.getProductId(), request.getQuantity());
            
            ResponseEntity<PaymentResponse> paymentResponse = restTemplate.postForEntity(
                paymentUrl, 
                paymentRequest, 
                PaymentResponse.class
            );

            log.info("Order completed - OrderId: {}", orderId);
            
            return ResponseEntity.ok(new OrderResponse(
                orderId, 
                "SUCCESS", 
                "Order created successfully"
            ));

        } catch (Exception e) {
            log.error("Order failed - OrderId: {}, Error: {}", orderId, e.getMessage());
            return ResponseEntity.status(500).body(new OrderResponse(
                orderId, 
                "FAILED", 
                "Order creation failed: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Order Service is healthy!");
    }

    // Inner DTOs for Payment Service communication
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
}
