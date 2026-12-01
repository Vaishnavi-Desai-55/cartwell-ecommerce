package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.ReviewRequest;
import com.example.ecommerce_backend.dto.ReviewResponse;
import com.example.ecommerce_backend.service.ReviewService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<ReviewResponse> createReview(
            @Valid @RequestBody ReviewRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(reviewService.createReview(request));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ReviewResponse>> getReviewsByProduct(
            @PathVariable
            @Positive(message = "Product id must be positive")
            Long productId) {

        return ResponseEntity.ok(
                reviewService.getReviewsByProduct(productId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReviewResponse> getReviewById(
            @PathVariable
            @Positive(message = "Review id must be positive")
            Long id) {

        return ResponseEntity.ok(
                reviewService.getReviewById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReviewResponse> updateReview(
            @PathVariable
            @Positive(message = "Review id must be positive")
            Long id,
            @Valid @RequestBody ReviewRequest request) {

        return ResponseEntity.ok(
                reviewService.updateReview(
                        id,
                        request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable
            @Positive(message = "Review id must be positive")
            Long id) {

        reviewService.deleteReview(id);

        return ResponseEntity.noContent().build();
    }
}