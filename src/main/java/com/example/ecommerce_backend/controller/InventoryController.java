package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.InventoryRequest;
import com.example.ecommerce_backend.dto.InventoryResponse;
import com.example.ecommerce_backend.service.InventoryService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventoryResponse> createInventory(
            @Valid @RequestBody InventoryRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(inventoryService.createInventory(request));
    }

    @GetMapping("/{productVariantId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<InventoryResponse> getInventory(
            @PathVariable
            @Positive(message = "Product variant id must be positive")
            Long productVariantId) {

        return ResponseEntity.ok(
                inventoryService
                        .getInventoryByVariantId(
                                productVariantId));
    }

    @PutMapping("/{productVariantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventoryResponse> updateInventory(
            @PathVariable
            @Positive(message = "Product variant id must be positive")
            Long productVariantId,
            @Valid @RequestBody InventoryRequest request) {

        return ResponseEntity.ok(
                inventoryService.updateInventory(
                        productVariantId,
                        request));
    }

    @PatchMapping("/{productVariantId}/increase")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> increaseStock(
            @PathVariable
            @Positive(message = "Product variant id must be positive")
            Long productVariantId,
            @RequestParam
            @Positive(message = "Quantity must be positive")
            Integer quantity) {

        inventoryService.increaseStock(
                productVariantId,
                quantity);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{productVariantId}/decrease")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> decreaseStock(
            @PathVariable
            @Positive(message = "Product variant id must be positive")
            Long productVariantId,
            @RequestParam
            @Positive(message = "Quantity must be positive")
            Integer quantity) {

        inventoryService.decreaseStock(
                productVariantId,
                quantity);

        return ResponseEntity.noContent().build();
    }
}