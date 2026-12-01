package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.InventoryRequest;
import com.example.ecommerce_backend.dto.InventoryResponse;
import com.example.ecommerce_backend.entity.Inventory;
import com.example.ecommerce_backend.entity.ProductVariant;
import com.example.ecommerce_backend.exception.InsufficientStockException;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.repository.InventoryRepository;
import com.example.ecommerce_backend.repository.ProductVariantRepository;
import com.example.ecommerce_backend.service.InventoryService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductVariantRepository productVariantRepository;

    @Override
    @Transactional
    public InventoryResponse createInventory(
            InventoryRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Inventory request cannot be null");
        }

        validateProductVariantId(
                request.getProductVariantId());

        validateQuantity(
                request.getAvailableQuantity());

        if (inventoryRepository.existsByProductVariantId(
                request.getProductVariantId())) {

            throw new IllegalArgumentException(
                    "Inventory already exists for this product variant");
        }

        ProductVariant variant =
                productVariantRepository.findById(
                                request.getProductVariantId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Product variant not found with id: "
                                                + request.getProductVariantId()));

        if (variant.getId() == null) {
            throw new IllegalStateException(
                    "Product variant has an invalid id");
        }

        Inventory inventory = Inventory.builder()
                .productVariant(variant)
                .availableQuantity(
                        request.getAvailableQuantity())
                .reservedQuantity(0)
                .build();

        Inventory savedInventory =
                inventoryRepository.save(inventory);

        return mapToResponse(savedInventory);
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryResponse getInventoryByVariantId(
            Long productVariantId) {

        validateProductVariantId(productVariantId);

        Inventory inventory =
                inventoryRepository
                        .findByProductVariantId(
                                productVariantId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found for product variant: "
                                                + productVariantId));

        return mapToResponse(inventory);
    }

    @Override
    @Transactional
    public InventoryResponse updateInventory(
            Long productVariantId,
            InventoryRequest request) {

        validateProductVariantId(productVariantId);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Inventory request cannot be null");
        }

        validateQuantity(
                request.getAvailableQuantity());

        Inventory inventory =
                inventoryRepository
                        .findByProductVariantIdForUpdate(
                                productVariantId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found for product variant: "
                                                + productVariantId));

        int reservedQuantity =
                inventory.getReservedQuantity() != null
                        ? inventory.getReservedQuantity()
                        : 0;

        if (reservedQuantity < 0) {
            throw new IllegalStateException(
                    "Inventory contains an invalid reserved quantity");
        }

        if (request.getAvailableQuantity()
                < reservedQuantity) {

            throw new IllegalArgumentException(
                    "Available quantity cannot be less than reserved quantity");
        }

        inventory.setAvailableQuantity(
                request.getAvailableQuantity());

        Inventory updatedInventory =
                inventoryRepository.save(inventory);

        return mapToResponse(updatedInventory);
    }

    @Override
    @Transactional
    public void increaseStock(
            Long productVariantId,
            Integer quantity) {

        validateProductVariantId(productVariantId);
        validateStockChangeQuantity(quantity);

        Inventory inventory =
                inventoryRepository
                        .findByProductVariantIdForUpdate(
                                productVariantId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found for product variant: "
                                                + productVariantId));

        int currentQuantity =
                inventory.getAvailableQuantity() != null
                        ? inventory.getAvailableQuantity()
                        : 0;

        if (currentQuantity < 0) {
            throw new IllegalStateException(
                    "Inventory contains an invalid available quantity");
        }

        if ((long) currentQuantity + quantity
                > Integer.MAX_VALUE) {

            throw new IllegalArgumentException(
                    "Stock quantity exceeds the maximum allowed value");
        }

        inventory.setAvailableQuantity(
                currentQuantity + quantity);

        inventoryRepository.save(inventory);
    }

    @Override
    @Transactional
    public void decreaseStock(
            Long productVariantId,
            Integer quantity) {

        validateProductVariantId(productVariantId);
        validateStockChangeQuantity(quantity);

        Inventory inventory =
                inventoryRepository
                        .findByProductVariantIdForUpdate(
                                productVariantId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found for product variant: "
                                                + productVariantId));

        int availableQuantity =
                inventory.getAvailableQuantity() != null
                        ? inventory.getAvailableQuantity()
                        : 0;

        if (availableQuantity < 0) {
            throw new IllegalStateException(
                    "Inventory contains an invalid available quantity");
        }

        if (availableQuantity < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for product variant: "
                            + productVariantId);
        }

        inventory.setAvailableQuantity(
                availableQuantity - quantity);

        inventoryRepository.save(inventory);
    }

    private void validateProductVariantId(
            Long productVariantId) {

        if (productVariantId == null
                || productVariantId < 1) {

            throw new IllegalArgumentException(
                    "Product variant id must be a positive number");
        }
    }

    private void validateQuantity(
            Integer quantity) {

        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException(
                    "Available quantity cannot be negative");
        }
    }

    private void validateStockChangeQuantity(
            Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }
    }

    private InventoryResponse mapToResponse(
            Inventory inventory) {

        if (inventory == null) {
            throw new IllegalStateException(
                    "Inventory cannot be null");
        }

        if (inventory.getProductVariant() == null
                || inventory.getProductVariant().getId() == null) {

            throw new IllegalStateException(
                    "Inventory has an invalid product variant");
        }

        return InventoryResponse.builder()
                .id(inventory.getId())
                .productVariantId(
                        inventory.getProductVariant().getId())
                .availableQuantity(
                        inventory.getAvailableQuantity())
                .reservedQuantity(
                        inventory.getReservedQuantity())
                .build();
    }
}