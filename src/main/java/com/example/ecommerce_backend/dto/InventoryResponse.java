package com.example.ecommerce_backend.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryResponse {

    private Long id;
    private Long productVariantId;
    private Integer availableQuantity;
    private Integer reservedQuantity;
}