package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.CouponApplyResponse;
import com.example.ecommerce_backend.dto.CouponRequest;
import com.example.ecommerce_backend.dto.CouponResponse;
import com.example.ecommerce_backend.entity.Coupon;
import com.example.ecommerce_backend.enums.DiscountType;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.repository.CouponRepository;
import com.example.ecommerce_backend.service.CouponService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    private static final int MAX_CODE_LENGTH = 50;

    private final CouponRepository couponRepository;

    @Override
    @Transactional
    public CouponResponse createCoupon(
            CouponRequest request) {

        validateCouponRequest(request);

        String code =
                normalizeCode(request.getCode());

        if (couponRepository.existsByCode(code)) {

            throw new IllegalArgumentException(
                    "Coupon code already exists");
        }

        Coupon coupon = Coupon.builder()
                .code(code)
                .discountType(
                        request.getDiscountType())
                .discountValue(
                        request.getDiscountValue())
                .minimumOrderAmount(
                        request.getMinimumOrderAmount())
                .maximumDiscountAmount(
                        request.getMaximumDiscountAmount())
                .startDate(
                        request.getStartDate())
                .expiryDate(
                        request.getExpiryDate())
                .usageLimit(
                        request.getUsageLimit())
                .usedCount(0)
                .active(
                        request.getActive() == null
                                || request.getActive())
                .build();

        Coupon savedCoupon =
                couponRepository.save(coupon);

        return mapToResponse(savedCoupon);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponResponse> getAllCoupons() {

        return couponRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CouponResponse getCouponById(
            Long id) {

        Coupon coupon =
                getCoupon(id);

        return mapToResponse(coupon);
    }

    @Override
    @Transactional
    public CouponResponse updateCoupon(
            Long id,
            CouponRequest request) {

        Coupon coupon =
                getCoupon(id);

        validateCouponRequest(request);

        String code =
                normalizeCode(request.getCode());

        if (!coupon.getCode().equals(code)
                && couponRepository.existsByCode(code)) {

            throw new IllegalArgumentException(
                    "Coupon code already exists");
        }

        int currentUsedCount =
                coupon.getUsedCount() != null
                        ? coupon.getUsedCount()
                        : 0;

        if (currentUsedCount < 0) {

            throw new IllegalArgumentException(
                    "Current coupon usage count is invalid");
        }

        if (request.getUsageLimit() != null
                && request.getUsageLimit()
                < currentUsedCount) {

            throw new IllegalArgumentException(
                    "Usage limit cannot be less than the current used count: "
                            + currentUsedCount);
        }

        coupon.setCode(code);

        coupon.setDiscountType(
                request.getDiscountType());

        coupon.setDiscountValue(
                request.getDiscountValue());

        coupon.setMinimumOrderAmount(
                request.getMinimumOrderAmount());

        coupon.setMaximumDiscountAmount(
                request.getMaximumDiscountAmount());

        coupon.setStartDate(
                request.getStartDate());

        coupon.setExpiryDate(
                request.getExpiryDate());

        coupon.setUsageLimit(
                request.getUsageLimit());

        coupon.setUsedCount(
                currentUsedCount);

        if (request.getActive() != null) {

            coupon.setActive(
                    request.getActive());
        }

        Coupon updatedCoupon =
                couponRepository.save(coupon);

        return mapToResponse(updatedCoupon);
    }

    @Override
    @Transactional
    public void deleteCoupon(Long id) {

        Coupon coupon =
                getCoupon(id);

        couponRepository.delete(coupon);
    }

    @Override
    @Transactional
    public CouponApplyResponse applyCoupon(
            String code,
            BigDecimal orderAmount) {

        if (orderAmount == null
                || orderAmount.compareTo(
                        BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Order amount must be greater than 0");
        }

        String normalizedCode =
                normalizeCode(code);

        Coupon coupon =
                couponRepository
                        .findByCode(normalizedCode)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Coupon not found"));

        validateCouponForApplication(
                coupon,
                orderAmount);

        BigDecimal discountAmount =
                calculateDiscount(
                        coupon,
                        orderAmount);

        /*
         * Coupon usage is NOT increased here.
         *
         * This method only validates the coupon
         * and calculates the preview discount.
         *
         * usedCount is increased only after
         * successful payment, under a pessimistic
         * coupon lock in PaymentServiceImpl.
         */
        BigDecimal finalAmount =
                orderAmount.subtract(
                        discountAmount);

        return CouponApplyResponse.builder()
                .code(coupon.getCode())
                .orderAmount(orderAmount)
                .discountAmount(discountAmount)
                .finalAmount(finalAmount)
                .build();
    }

    private BigDecimal calculateDiscount(
            Coupon coupon,
            BigDecimal orderAmount) {

        BigDecimal discountAmount;

        if (coupon.getDiscountType()
                == DiscountType.PERCENTAGE) {

            discountAmount =
                    orderAmount
                            .multiply(
                                    coupon.getDiscountValue())
                            .divide(
                                    BigDecimal.valueOf(100),
                                    2,
                                    RoundingMode.HALF_UP);

        } else {

            discountAmount =
                    coupon.getDiscountValue();
        }

        if (coupon.getMaximumDiscountAmount()
                != null
                && discountAmount.compareTo(
                        coupon.getMaximumDiscountAmount())
                > 0) {

            discountAmount =
                    coupon.getMaximumDiscountAmount();
        }

        if (discountAmount.compareTo(
                orderAmount) > 0) {

            discountAmount =
                    orderAmount;
        }

        return discountAmount.setScale(
                2,
                RoundingMode.HALF_UP);
    }

    private void validateCouponForApplication(
            Coupon coupon,
            BigDecimal orderAmount) {

        if (coupon == null) {

            throw new IllegalArgumentException(
                    "Coupon cannot be null");
        }

        if (orderAmount == null
                || orderAmount.compareTo(
                        BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Order amount must be greater than 0");
        }

        if (coupon.getDiscountType() == null) {

            throw new IllegalArgumentException(
                    "Coupon discount type is invalid");
        }

        if (coupon.getDiscountValue() == null
                || coupon.getDiscountValue()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Coupon discount value is invalid");
        }

        if (coupon.getStartDate() == null
                || coupon.getExpiryDate() == null) {

            throw new IllegalArgumentException(
                    "Coupon validity dates are invalid");
        }

        if (coupon.getStartDate()
                .isAfter(coupon.getExpiryDate())) {

            throw new IllegalArgumentException(
                    "Coupon validity dates are invalid");
        }

        LocalDateTime now =
                LocalDateTime.now();

        if (!Boolean.TRUE.equals(
                coupon.getActive())) {

            throw new IllegalArgumentException(
                    "Coupon is inactive");
        }

        if (now.isBefore(
                coupon.getStartDate())) {

            throw new IllegalArgumentException(
                    "Coupon is not active yet");
        }

        if (now.isAfter(
                coupon.getExpiryDate())) {

            throw new IllegalArgumentException(
                    "Coupon has expired");
        }

        int usedCount =
                coupon.getUsedCount() != null
                        ? coupon.getUsedCount()
                        : 0;

        if (usedCount < 0) {

            throw new IllegalArgumentException(
                    "Coupon usage count is invalid");
        }

        if (coupon.getUsageLimit() != null
                && usedCount
                >= coupon.getUsageLimit()) {

            throw new IllegalArgumentException(
                    "Coupon usage limit reached");
        }

        if (coupon.getMinimumOrderAmount()
                != null
                && coupon.getMinimumOrderAmount()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Coupon minimum order amount is invalid");
        }

        if (coupon.getMinimumOrderAmount()
                != null
                && orderAmount.compareTo(
                        coupon.getMinimumOrderAmount())
                < 0) {

            throw new IllegalArgumentException(
                    "Minimum order amount is "
                            + coupon.getMinimumOrderAmount());
        }

        if (coupon.getMaximumDiscountAmount()
                != null
                && coupon.getMaximumDiscountAmount()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Coupon maximum discount amount is invalid");
        }

        if (coupon.getDiscountType()
                == DiscountType.PERCENTAGE
                && coupon.getDiscountValue()
                        .compareTo(
                                BigDecimal.valueOf(100)) > 0) {

            throw new IllegalArgumentException(
                    "Percentage discount cannot exceed 100");
        }
    }

    private void validateCouponRequest(
            CouponRequest request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Coupon request cannot be null");
        }

        if (request.getCode() == null
                || request.getCode()
                        .trim()
                        .isEmpty()) {

            throw new IllegalArgumentException(
                    "Coupon code is required");
        }

        if (request.getCode()
                .trim()
                .length() > MAX_CODE_LENGTH) {

            throw new IllegalArgumentException(
                    "Coupon code must not exceed "
                            + MAX_CODE_LENGTH
                            + " characters");
        }

        if (request.getDiscountType() == null) {

            throw new IllegalArgumentException(
                    "Discount type is required");
        }

        if (request.getDiscountValue() == null
                || request.getDiscountValue()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Discount value cannot be negative");
        }

        if (request.getStartDate() == null
                || request.getExpiryDate() == null) {

            throw new IllegalArgumentException(
                    "Start date and expiry date are required");
        }

        if (request.getStartDate()
                .isAfter(request.getExpiryDate())) {

            throw new IllegalArgumentException(
                    "Start date must be before expiry date");
        }

        if (request.getUsageLimit() != null
                && request.getUsageLimit() < 0) {

            throw new IllegalArgumentException(
                    "Usage limit cannot be negative");
        }

        if (request.getDiscountType()
                == DiscountType.PERCENTAGE
                && request.getDiscountValue()
                        .compareTo(
                                BigDecimal.valueOf(100)) > 0) {

            throw new IllegalArgumentException(
                    "Percentage discount cannot exceed 100");
        }

        if (request.getMinimumOrderAmount()
                != null
                && request.getMinimumOrderAmount()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Minimum order amount cannot be negative");
        }

        if (request.getMaximumDiscountAmount()
                != null
                && request.getMaximumDiscountAmount()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Maximum discount amount cannot be negative");
        }
    }

    private Coupon getCoupon(Long id) {

        if (id == null || id < 1) {

            throw new IllegalArgumentException(
                    "Coupon id must be a positive number");
        }

        return couponRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Coupon not found"));
    }

    private String normalizeCode(
            String code) {

        if (code == null
                || code.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Coupon code is required");
        }

        String normalizedCode =
                code.trim().toUpperCase();

        if (normalizedCode.length()
                > MAX_CODE_LENGTH) {

            throw new IllegalArgumentException(
                    "Coupon code must not exceed "
                            + MAX_CODE_LENGTH
                            + " characters");
        }

        return normalizedCode;
    }

    private CouponResponse mapToResponse(
            Coupon coupon) {

        return CouponResponse.builder()
                .id(coupon.getId())
                .code(coupon.getCode())
                .discountType(
                        coupon.getDiscountType())
                .discountValue(
                        coupon.getDiscountValue())
                .minimumOrderAmount(
                        coupon.getMinimumOrderAmount())
                .maximumDiscountAmount(
                        coupon.getMaximumDiscountAmount())
                .startDate(
                        coupon.getStartDate())
                .expiryDate(
                        coupon.getExpiryDate())
                .usageLimit(
                        coupon.getUsageLimit())
                .usedCount(
                        coupon.getUsedCount())
                .active(
                        coupon.getActive())
                .build();
    }
}