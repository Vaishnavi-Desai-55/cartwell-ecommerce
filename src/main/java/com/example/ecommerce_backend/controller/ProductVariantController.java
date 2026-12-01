package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.ProductVariantRequest;
import com.example.ecommerce_backend.dto.ProductVariantResponse;
import com.example.ecommerce_backend.service.ProductVariantService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/variants")
@RequiredArgsConstructor
public class ProductVariantController {

    private final ProductVariantService productVariantService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductVariantResponse> createVariant(
            @Valid @RequestBody ProductVariantRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(productVariantService.createVariant(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductVariantResponse> getVariantById(
            @PathVariable
            @Positive(message = "Variant id must be positive")
            Long id) {

        return ResponseEntity.ok(
                productVariantService.getVariantById(id));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ProductVariantResponse>>
    getVariantsByProduct(
            @PathVariable
            @Positive(message = "Product id must be positive")
            Long productId) {

        return ResponseEntity.ok(
                productVariantService
                        .getVariantsByProduct(productId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductVariantResponse> updateVariant(
            @PathVariable
            @Positive(message = "Variant id must be positive")
            Long id,
            @Valid @RequestBody ProductVariantRequest request) {

        return ResponseEntity.ok(
                productVariantService
                        .updateVariant(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteVariant(
            @PathVariable
            @Positive(message = "Variant id must be positive")
            Long id) {

        productVariantService.deleteVariant(id);

        return ResponseEntity.noContent().build();
    }
}