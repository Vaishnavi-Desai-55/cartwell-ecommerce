package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.CartItemRequest;
import com.example.ecommerce_backend.dto.CartResponse;

public interface CartService {

    CartResponse getCart();

    CartResponse addItem(CartItemRequest request);

    CartResponse updateItem(Long productVariantId, Integer quantity);

    void removeItem(Long productVariantId);

    void clearCart();
}