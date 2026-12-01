package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.CategoryRequest;
import com.example.ecommerce_backend.dto.CategoryResponse;
import com.example.ecommerce_backend.entity.Category;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.repository.CategoryRepository;
import com.example.ecommerce_backend.service.CategoryService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    @Transactional
    public CategoryResponse createCategory(
            CategoryRequest request) {

        validateRequest(request);

        String name = request.getName().trim();

        if (name.isEmpty()) {
            throw new IllegalArgumentException(
                    "Category name is required");
        }

        if (categoryRepository.existsByName(name)) {
            throw new IllegalArgumentException(
                    "Category already exists");
        }

        Category category = Category.builder()
                .name(name)
                .description(request.getDescription())
                .build();

        Category savedCategory =
                categoryRepository.save(category);

        return mapToResponse(savedCategory);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {

        validateId(id);

        Category category =
                categoryRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Category not found with id: "
                                                + id));

        return mapToResponse(category);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {

        return categoryRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(
            Long id,
            CategoryRequest request) {

        validateId(id);
        validateRequest(request);

        String name = request.getName().trim();

        if (name.isEmpty()) {
            throw new IllegalArgumentException(
                    "Category name is required");
        }

        Category category =
                categoryRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Category not found with id: "
                                                + id));

        if (!category.getName().equals(name)
                && categoryRepository.existsByName(name)) {

            throw new IllegalArgumentException(
                    "Category already exists");
        }

        category.setName(name);
        category.setDescription(request.getDescription());

        Category updatedCategory =
                categoryRepository.save(category);

        return mapToResponse(updatedCategory);
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {

        validateId(id);

        Category category =
                categoryRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Category not found with id: "
                                                + id));

        categoryRepository.delete(category);
    }

    private void validateRequest(
            CategoryRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Category request cannot be null");
        }

        if (request.getName() == null
                || request.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Category name is required");
        }
    }

    private void validateId(Long id) {

        if (id == null || id < 1) {
            throw new IllegalArgumentException(
                    "Category id must be a positive number");
        }
    }

    private CategoryResponse mapToResponse(
            Category category) {

        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .build();
    }
}