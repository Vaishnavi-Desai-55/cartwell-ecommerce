package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.WishlistResponse;
import com.example.ecommerce_backend.entity.ProductVariant;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.entity.Wishlist;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.ProductVariantRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.repository.WishlistRepository;
import com.example.ecommerce_backend.service.WishlistService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WishlistServiceImpl implements WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductVariantRepository productVariantRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<WishlistResponse> getWishlist() {

        User user = getCurrentUser();

        return wishlistRepository
                .findByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public WishlistResponse addToWishlist(
            Long productVariantId) {

        validateProductVariantId(productVariantId);

        User user = getCurrentUser();

        ProductVariant variant = productVariantRepository
                .findByIdAndActiveTrue(productVariantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active product variant not found with id: "
                                        + productVariantId));

        if (wishlistRepository
                .existsByUserIdAndProductVariantId(
                        user.getId(),
                        productVariantId)) {

            throw new IllegalArgumentException(
                    "Product variant is already in wishlist");
        }

        Wishlist wishlist = Wishlist.builder()
                .user(user)
                .productVariant(variant)
                .build();

        Wishlist savedWishlist =
                wishlistRepository.save(wishlist);

        return mapToResponse(savedWishlist);
    }

    @Override
    @Transactional
    public void removeFromWishlist(
            Long productVariantId) {

        validateProductVariantId(productVariantId);

        User user = getCurrentUser();

        Wishlist wishlist = wishlistRepository
                .findByUserIdAndProductVariantId(
                        user.getId(),
                        productVariantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product variant not found in wishlist"));

        wishlistRepository.delete(wishlist);
    }

    @Override
    @Transactional
    public void clearWishlist() {

        User user = getCurrentUser();

        List<Wishlist> wishlistItems =
                wishlistRepository.findByUserId(user.getId());

        wishlistRepository.deleteAll(wishlistItems);
    }

    private void validateProductVariantId(Long productVariantId) {

        if (productVariantId == null || productVariantId < 1) {
            throw new IllegalArgumentException(
                    "Product variant id must be a positive number");
        }
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new UnauthorizedException(
                    "User is not authenticated");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }

    private WishlistResponse mapToResponse(
            Wishlist wishlist) {

        ProductVariant variant =
                wishlist.getProductVariant();

        return WishlistResponse.builder()
        .id(wishlist.getId())
        .productId(variant.getProduct().getId())
        .productVariantId(variant.getId())
        .sku(variant.getSku())
        .variantName(variant.getVariantName())
        .price(variant.getPrice())
        .size(variant.getSize())
        .color(variant.getColor())
        .createdAt(wishlist.getCreatedAt())
        .build();
    }
}