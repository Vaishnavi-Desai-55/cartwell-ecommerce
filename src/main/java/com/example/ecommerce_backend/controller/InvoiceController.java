package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.InvoiceResponse;
import com.example.ecommerce_backend.service.InvoiceService;

import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping("/generate/{orderId}")
    public ResponseEntity<InvoiceResponse> generateInvoice(
            @PathVariable
            @Positive(message = "Order id must be positive")
            Long orderId) {

        return ResponseEntity.ok(
                invoiceService.generateInvoice(orderId));
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<InvoiceResponse> getInvoiceByOrderId(
            @PathVariable
            @Positive(message = "Order id must be positive")
            Long orderId) {

        return ResponseEntity.ok(
                invoiceService.getInvoiceByOrderId(orderId));
    }
}