package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.ProductRequest;
import com.example.ecommerce_backend.dto.ProductResponse;
import com.example.ecommerce_backend.entity.Category;
import com.example.ecommerce_backend.entity.Product;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.repository.CategoryRepository;
import com.example.ecommerce_backend.repository.ProductRepository;
import com.example.ecommerce_backend.service.ProductService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {

        validateRequest(request);

        validateCategoryId(request.getCategoryId());

        String productName = request.getName().trim();

        if (productName.isEmpty()) {
            throw new IllegalArgumentException(
                    "Product name is required");
        }

        Category category = categoryRepository
                .findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Category not found with id: "
                                        + request.getCategoryId()));

        Product product = Product.builder()
                .name(productName)
                .description(request.getDescription())
                .category(category)
                .active(
                        request.getActive() != null
                                ? request.getActive()
                                : true)
                .build();

        Product savedProduct =
                productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {

        validateProductId(id);

        Product product = productRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: "
                                        + id));

        return mapToResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        return productRepository
                .findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(
            Long categoryId) {

        validateCategoryId(categoryId);

        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException(
                    "Category not found with id: "
                            + categoryId);
        }

        return productRepository
                .findByCategoryId(categoryId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {

        return productRepository
                .findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(
            Long id,
            ProductRequest request) {

        validateProductId(id);
        validateRequest(request);
        validateCategoryId(request.getCategoryId());

        String productName = request.getName().trim();

        if (productName.isEmpty()) {
            throw new IllegalArgumentException(
                    "Product name is required");
        }

        Product product = productRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: "
                                        + id));

        Category category = categoryRepository
                .findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Category not found with id: "
                                        + request.getCategoryId()));

        product.setName(productName);
        product.setDescription(request.getDescription());
        product.setCategory(category);

        if (request.getActive() != null) {
            product.setActive(request.getActive());
        }

        Product updatedProduct =
                productRepository.save(product);

        return mapToResponse(updatedProduct);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {

        validateProductId(id);

        Product product = productRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: "
                                        + id));

        productRepository.delete(product);
    }

    private void validateRequest(ProductRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Product request cannot be null");
        }

        if (request.getName() == null
                || request.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Product name is required");
        }
    }

    private void validateProductId(Long id) {

        if (id == null || id < 1) {
            throw new IllegalArgumentException(
                    "Product id must be a positive number");
        }
    }

    private void validateCategoryId(Long categoryId) {

        if (categoryId == null || categoryId < 1) {
            throw new IllegalArgumentException(
                    "Category id must be a positive number");
        }
    }

    private ProductResponse mapToResponse(
            Product product) {

        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .categoryId(product.getCategory().getId())
                .categoryName(product.getCategory().getName())
                .active(product.getActive())
                .build();
    }
}