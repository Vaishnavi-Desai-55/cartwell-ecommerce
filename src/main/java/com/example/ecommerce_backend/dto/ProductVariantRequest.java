package com.example.ecommerce_backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductVariantRequest {

    @NotBlank(message = "SKU is required")
    @Size(
            max = 100,
            message = "SKU must not exceed 100 characters"
    )
    private String sku;

    @NotBlank(message = "Variant name is required")
    @Size(
            max = 100,
            message = "Variant name must not exceed 100 characters"
    )
    private String variantName;

    @Size(
            max = 50,
            message = "Size must not exceed 50 characters"
    )
    private String size;

    @Size(
            max = 50,
            message = "Color must not exceed 50 characters"
    )
    private String color;

    @NotNull(message = "Price is required")
    @DecimalMin(
            value = "0.01",
            message = "Price must be greater than 0"
    )
    private BigDecimal price;

    @NotNull(message = "Product ID is required")
    @Positive(message = "Product ID must be positive")
    private Long productId;

    private Boolean active = true;
}