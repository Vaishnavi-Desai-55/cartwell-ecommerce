package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.ShippingRequest;
import com.example.ecommerce_backend.dto.ShippingResponse;
import com.example.ecommerce_backend.service.ShippingService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shipping")
@RequiredArgsConstructor
public class ShippingController {

    private final ShippingService shippingService;

    @PostMapping("/order/{orderId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ShippingResponse> createShipping(
            @PathVariable
            @Positive(message = "Order id must be positive")
            Long orderId,
            @Valid @RequestBody ShippingRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        shippingService.createShipping(
                                orderId,
                                request));
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ShippingResponse> getShippingByOrderId(
            @PathVariable
            @Positive(message = "Order id must be positive")
            Long orderId) {

        return ResponseEntity.ok(
                shippingService.getShippingByOrderId(orderId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ShippingResponse> getShippingById(
            @PathVariable
            @Positive(message = "Shipping id must be positive")
            Long id) {

        return ResponseEntity.ok(
                shippingService.getShippingById(id));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShippingResponse> updateShippingStatus(
            @PathVariable
            @Positive(message = "Shipping id must be positive")
            Long id,
            @RequestParam String status) {

        return ResponseEntity.ok(
                shippingService.updateShippingStatus(
                        id,
                        status));
    }

    @PutMapping("/{id}/tracking")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShippingResponse> updateTrackingNumber(
            @PathVariable
            @Positive(message = "Shipping id must be positive")
            Long id,
            @RequestParam String trackingNumber) {

        return ResponseEntity.ok(
                shippingService.updateTrackingNumber(
                        id,
                        trackingNumber));
    }
}