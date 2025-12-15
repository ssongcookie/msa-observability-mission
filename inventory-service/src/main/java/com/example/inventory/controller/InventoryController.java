package com.example.inventory.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    // 간단한 재고 데이터 (In-Memory)
    private final Map<String, Integer> inventory = new HashMap<>();

    public InventoryController() {
        // 초기 재고 설정
        inventory.put("PROD-001", 100);
        inventory.put("PROD-002", 50);
        inventory.put("PROD-003", 200);
    }

    @PostMapping("/check")
    public ResponseEntity<InventoryResponse> checkInventory(@RequestBody InventoryRequest request) {
        
        log.info("Inventory check - ProductId: {}, Quantity: {}",
                 request.getProductId(), request.getQuantity());

        Integer availableStock = inventory.getOrDefault(request.getProductId(), 0);
        
        if (availableStock >= request.getQuantity()) {
            // 재고 차감
            inventory.put(request.getProductId(), availableStock - request.getQuantity());
            
            log.info("Inventory available - ProductId: {}, Remaining: {}",
                     request.getProductId(), inventory.get(request.getProductId()));
            
            return ResponseEntity.ok(new InventoryResponse(
                true, 
                "Inventory available. Remaining: " + inventory.get(request.getProductId())
            ));
        } else {
            log.warn("Insufficient inventory - ProductId: {}, Available: {}, Requested: {}",
                     request.getProductId(), availableStock, request.getQuantity());
            
            return ResponseEntity.ok(new InventoryResponse(
                false, 
                "Insufficient inventory. Available: " + availableStock
            ));
        }
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Integer>> getInventoryStatus() {
        return ResponseEntity.ok(inventory);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Inventory Service is healthy!");
    }

    // DTOs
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
