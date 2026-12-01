package com.example.ecommerce_backend.entity;

import com.example.ecommerce_backend.enums.DiscountType;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "coupons",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_coupon_code",
                        columnNames = "code"
                )
        }
)
@org.hibernate.annotations.Check(
        constraints = """
                discount_value > 0
                AND (minimum_order_amount IS NULL OR minimum_order_amount >= 0)
                AND (maximum_discount_amount IS NULL OR maximum_discount_amount >= 0)
                AND (usage_limit IS NULL OR usage_limit >= 0)
                AND used_count >= 0
                """
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            nullable = false,
            unique = true,
            length = 50
    )
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 20
    )
    private DiscountType discountType;

    @Column(
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal discountValue;

    @Column(
            precision = 10,
            scale = 2
    )
    private BigDecimal minimumOrderAmount;

    @Column(
            precision = 10,
            scale = 2
    )
    private BigDecimal maximumDiscountAmount;

    @Column(nullable = false)
    private LocalDateTime startDate;

    @Column(nullable = false)
    private LocalDateTime expiryDate;

    @Column
    private Integer usageLimit;

    @Column(nullable = false)
    @Builder.Default
    private Integer usedCount = 0;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;
}