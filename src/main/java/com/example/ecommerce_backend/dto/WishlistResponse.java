package com.example.ecommerce_backend.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistResponse {

    private Long id;

    private Long productId;

    private Long productVariantId;

    private String sku;

    private String variantName;

    private BigDecimal price;

    private String size;

    private String color;

    private LocalDateTime createdAt;
}