package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.PaymentCallbackRequest;
import com.example.ecommerce_backend.dto.PaymentRequest;
import com.example.ecommerce_backend.dto.PaymentResponse;
import com.example.ecommerce_backend.service.PaymentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    public ResponseEntity<PaymentResponse> initiatePayment(
            @Valid @RequestBody PaymentRequest request) {

        return ResponseEntity.ok(
                paymentService.initiatePayment(request));
    }

    @PostMapping("/callback")
    public ResponseEntity<PaymentResponse> handlePaymentCallback(
            @Valid @RequestBody PaymentCallbackRequest request) {

        return ResponseEntity.ok(
                paymentService.handlePaymentCallback(request));
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<PaymentResponse> getPaymentByOrderId(
            @PathVariable
            @Positive(message = "Order id must be positive")
            Long orderId) {

        return ResponseEntity.ok(
                paymentService.getPaymentByOrderId(orderId));
    }
}