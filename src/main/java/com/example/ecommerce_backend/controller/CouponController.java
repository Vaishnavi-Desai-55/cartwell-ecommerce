package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.CouponApplyResponse;
import com.example.ecommerce_backend.dto.CouponRequest;
import com.example.ecommerce_backend.dto.CouponResponse;
import com.example.ecommerce_backend.service.CouponService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CouponResponse> createCoupon(
            @Valid @RequestBody CouponRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(couponService.createCoupon(request));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CouponResponse>> getAllCoupons() {

        return ResponseEntity.ok(
                couponService.getAllCoupons());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CouponResponse> getCouponById(
            @PathVariable
            @Positive(message = "Coupon id must be positive")
            Long id) {

        return ResponseEntity.ok(
                couponService.getCouponById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CouponResponse> updateCoupon(
            @PathVariable
            @Positive(message = "Coupon id must be positive")
            Long id,
            @Valid @RequestBody CouponRequest request) {

        return ResponseEntity.ok(
                couponService.updateCoupon(
                        id,
                        request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCoupon(
            @PathVariable
            @Positive(message = "Coupon id must be positive")
            Long id) {

        couponService.deleteCoupon(id);

        return ResponseEntity
                .noContent()
                .build();
    }

    @PostMapping("/apply")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CouponApplyResponse> applyCoupon(
            @RequestParam String code,
            @RequestParam
            @DecimalMin(
                    value = "0.01",
                    message = "Order amount must be greater than 0"
            )
            BigDecimal orderAmount) {

        return ResponseEntity.ok(
                couponService.applyCoupon(
                        code,
                        orderAmount));
    }
}