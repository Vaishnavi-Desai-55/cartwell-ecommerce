package com.example.ecommerce_backend.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariantResponse {

    private Long id;
    private String sku;
    private String variantName;
    private String size;
    private String color;
    private BigDecimal price;
    private Long productId;
    private Boolean active;
}