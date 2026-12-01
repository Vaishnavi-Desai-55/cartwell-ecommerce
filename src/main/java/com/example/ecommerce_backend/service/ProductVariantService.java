package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.ProductVariantRequest;
import com.example.ecommerce_backend.dto.ProductVariantResponse;

import java.util.List;

public interface ProductVariantService {

    ProductVariantResponse createVariant(ProductVariantRequest request);

    ProductVariantResponse getVariantById(Long id);

    List<ProductVariantResponse> getVariantsByProduct(Long productId);

    ProductVariantResponse updateVariant(Long id, ProductVariantRequest request);

    void deleteVariant(Long id);
}