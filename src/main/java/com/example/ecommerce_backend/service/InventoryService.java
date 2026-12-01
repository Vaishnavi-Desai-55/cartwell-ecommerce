package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.InventoryRequest;
import com.example.ecommerce_backend.dto.InventoryResponse;

public interface InventoryService {

    InventoryResponse createInventory(InventoryRequest request);

    InventoryResponse getInventoryByVariantId(Long productVariantId);

    InventoryResponse updateInventory(Long productVariantId, InventoryRequest request);

    void increaseStock(Long productVariantId, Integer quantity);

    void decreaseStock(Long productVariantId, Integer quantity);
}