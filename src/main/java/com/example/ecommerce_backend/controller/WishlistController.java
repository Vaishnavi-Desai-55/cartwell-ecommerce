package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.WishlistResponse;
import com.example.ecommerce_backend.service.WishlistService;

import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    public ResponseEntity<List<WishlistResponse>> getWishlist() {

        return ResponseEntity.ok(
                wishlistService.getWishlist());
    }

    @PostMapping("/{productVariantId}")
    public ResponseEntity<WishlistResponse> addToWishlist(
            @PathVariable
            @Positive(message = "Product variant id must be positive")
            Long productVariantId) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        wishlistService
                                .addToWishlist(productVariantId));
    }

    @DeleteMapping("/{productVariantId}")
    public ResponseEntity<Void> removeFromWishlist(
            @PathVariable
            @Positive(message = "Product variant id must be positive")
            Long productVariantId) {

        wishlistService.removeFromWishlist(
                productVariantId);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearWishlist() {

        wishlistService.clearWishlist();

        return ResponseEntity.noContent().build();
    }
}