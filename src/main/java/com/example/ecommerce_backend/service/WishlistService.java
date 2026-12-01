package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.WishlistResponse;

import java.util.List;

public interface WishlistService {

    List<WishlistResponse> getWishlist();

    WishlistResponse addToWishlist(Long productVariantId);

    void removeFromWishlist(Long productVariantId);

    void clearWishlist();
}