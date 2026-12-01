package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.CouponApplyResponse;
import com.example.ecommerce_backend.dto.CouponRequest;
import com.example.ecommerce_backend.dto.CouponResponse;

import java.math.BigDecimal;
import java.util.List;

public interface CouponService {

    CouponResponse createCoupon(CouponRequest request);

    List<CouponResponse> getAllCoupons();

    CouponResponse getCouponById(Long id);

    CouponResponse updateCoupon(
            Long id,
            CouponRequest request);

    void deleteCoupon(Long id);

    CouponApplyResponse applyCoupon(
            String code,
            BigDecimal orderAmount);
}