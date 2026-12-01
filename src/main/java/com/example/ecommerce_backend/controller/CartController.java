package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.CartItemRequest;
import com.example.ecommerce_backend.dto.CartResponse;
import com.example.ecommerce_backend.service.CartService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> getCart() {

        return ResponseEntity.ok(
                cartService.getCart());
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            @Valid @RequestBody CartItemRequest request) {

        return ResponseEntity.ok(
                cartService.addItem(request));
    }

    @PutMapping("/items/{productVariantId}")
    public ResponseEntity<CartResponse> updateItem(
            @PathVariable Long productVariantId,
            @RequestParam Integer quantity) {

        return ResponseEntity.ok(
                cartService.updateItem(
                        productVariantId,
                        quantity));
    }

    @DeleteMapping("/items/{productVariantId}")
    public ResponseEntity<Void> removeItem(
            @PathVariable Long productVariantId) {

        cartService.removeItem(productVariantId);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart() {

        cartService.clearCart();

        return ResponseEntity.noContent().build();
    }
}