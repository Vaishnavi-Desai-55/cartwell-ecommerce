package com.example.ecommerce_backend.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CouponApplyResponse {

    private String code;

    private BigDecimal orderAmount;

    private BigDecimal discountAmount;

    private BigDecimal finalAmount;
}