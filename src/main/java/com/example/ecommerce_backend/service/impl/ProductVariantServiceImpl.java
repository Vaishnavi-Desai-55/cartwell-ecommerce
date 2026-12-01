package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.ProductVariantRequest;
import com.example.ecommerce_backend.dto.ProductVariantResponse;
import com.example.ecommerce_backend.entity.Product;
import com.example.ecommerce_backend.entity.ProductVariant;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.repository.ProductRepository;
import com.example.ecommerce_backend.repository.ProductVariantRepository;
import com.example.ecommerce_backend.service.ProductVariantService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductVariantServiceImpl
        implements ProductVariantService {

    private final ProductVariantRepository productVariantRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public ProductVariantResponse createVariant(
            ProductVariantRequest request) {

        validateRequest(request);
        validateProductId(request.getProductId());

        String sku = request.getSku().trim();
        String variantName = request.getVariantName().trim();

        if (sku.isEmpty()) {
            throw new IllegalArgumentException(
                    "SKU is required");
        }

        if (variantName.isEmpty()) {
            throw new IllegalArgumentException(
                    "Variant name is required");
        }

        validatePrice(request.getPrice());

        if (productVariantRepository.existsBySku(sku)) {
            throw new IllegalArgumentException(
                    "SKU already exists");
        }

        Product product =
                productRepository.findById(
                                request.getProductId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Product not found with id: "
                                                + request.getProductId()));

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot create a variant for an inactive product");
        }

        ProductVariant variant = ProductVariant.builder()
                .sku(sku)
                .variantName(variantName)
                .size(request.getSize())
                .color(request.getColor())
                .price(request.getPrice())
                .product(product)
                .active(request.getActive() != null
                        ? request.getActive()
                        : true)
                .build();

        ProductVariant savedVariant =
                productVariantRepository.save(variant);

        return mapToResponse(savedVariant);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductVariantResponse getVariantById(
            Long id) {

        validateVariantId(id);

        ProductVariant variant =
                productVariantRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Product variant not found with id: "
                                                + id));

        return mapToResponse(variant);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductVariantResponse> getVariantsByProduct(
            Long productId) {

        validateProductId(productId);

        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException(
                    "Product not found with id: "
                            + productId);
        }

        return productVariantRepository
                .findByProductId(productId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductVariantResponse updateVariant(
            Long id,
            ProductVariantRequest request) {

        validateVariantId(id);
        validateRequest(request);
        validateProductId(request.getProductId());

        String sku = request.getSku().trim();
        String variantName = request.getVariantName().trim();

        if (sku.isEmpty()) {
            throw new IllegalArgumentException(
                    "SKU is required");
        }

        if (variantName.isEmpty()) {
            throw new IllegalArgumentException(
                    "Variant name is required");
        }

        validatePrice(request.getPrice());

        ProductVariant variant =
                productVariantRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Product variant not found with id: "
                                                + id));

        Product product =
                productRepository.findById(
                                request.getProductId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Product not found with id: "
                                                + request.getProductId()));

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign a variant to an inactive product");
        }

        if (!sku.equals(variant.getSku())
                && productVariantRepository.existsBySku(sku)) {

            throw new IllegalArgumentException(
                    "SKU already exists");
        }

        variant.setSku(sku);
        variant.setVariantName(variantName);
        variant.setSize(request.getSize());
        variant.setColor(request.getColor());
        variant.setPrice(request.getPrice());
        variant.setProduct(product);

        if (request.getActive() != null) {
            variant.setActive(request.getActive());
        }

        ProductVariant updatedVariant =
                productVariantRepository.save(variant);

        return mapToResponse(updatedVariant);
    }

    @Override
    @Transactional
    public void deleteVariant(Long id) {

        validateVariantId(id);

        ProductVariant variant =
                productVariantRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Product variant not found with id: "
                                                + id));

        productVariantRepository.delete(variant);
    }

    private void validateRequest(
            ProductVariantRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Product variant request cannot be null");
        }

        if (request.getSku() == null
                || request.getSku().isBlank()) {

            throw new IllegalArgumentException(
                    "SKU is required");
        }

        if (request.getVariantName() == null
                || request.getVariantName().isBlank()) {

            throw new IllegalArgumentException(
                    "Variant name is required");
        }

        if (request.getProductId() == null
                || request.getProductId() < 1) {

            throw new IllegalArgumentException(
                    "Product id must be a positive number");
        }
    }

    private void validatePrice(BigDecimal price) {

        if (price == null
                || price.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Price must be greater than zero");
        }
    }

    private void validateProductId(Long productId) {

        if (productId == null || productId < 1) {
            throw new IllegalArgumentException(
                    "Product id must be a positive number");
        }
    }

    private void validateVariantId(Long variantId) {

        if (variantId == null || variantId < 1) {
            throw new IllegalArgumentException(
                    "Product variant id must be a positive number");
        }
    }

    private ProductVariantResponse mapToResponse(
            ProductVariant variant) {

        return ProductVariantResponse.builder()
                .id(variant.getId())
                .sku(variant.getSku())
                .variantName(variant.getVariantName())
                .size(variant.getSize())
                .color(variant.getColor())
                .price(variant.getPrice())
                .productId(variant.getProduct().getId())
                .active(variant.getActive())
                .build();
    }
}