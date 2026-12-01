package com.example.ecommerce_backend.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItemResponse {

    private Long id;
    private Long productId;
    private Long productVariantId;
    private String sku;
    private String variantName;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal subtotal;
}