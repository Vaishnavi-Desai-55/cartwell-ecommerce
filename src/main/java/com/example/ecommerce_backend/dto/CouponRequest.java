package com.example.ecommerce_backend.dto;

import com.example.ecommerce_backend.enums.DiscountType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CouponRequest {

    @NotBlank(message = "Coupon code is required")
    @Size(
            max = 50,
            message = "Coupon code must not exceed 50 characters"
    )
    private String code;

    @NotNull(message = "Discount type is required")
    private DiscountType discountType;

    @NotNull(message = "Discount value is required")
    @DecimalMin(
            value = "0.01",
            message = "Discount value must be greater than 0"
    )
    private BigDecimal discountValue;

    @DecimalMin(
            value = "0.00",
            message = "Minimum order amount cannot be negative"
    )
    private BigDecimal minimumOrderAmount;

    @DecimalMin(
            value = "0.00",
            message = "Maximum discount amount cannot be negative"
    )
    private BigDecimal maximumDiscountAmount;

    @NotNull(message = "Start date is required")
    private LocalDateTime startDate;

    @NotNull(message = "Expiry date is required")
    private LocalDateTime expiryDate;

    @PositiveOrZero(
            message = "Usage limit cannot be negative"
    )
    private Integer usageLimit;

    private Boolean active;
}