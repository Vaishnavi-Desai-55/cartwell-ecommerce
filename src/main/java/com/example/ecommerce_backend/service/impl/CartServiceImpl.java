package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.CartItemRequest;
import com.example.ecommerce_backend.dto.CartItemResponse;
import com.example.ecommerce_backend.dto.CartResponse;
import com.example.ecommerce_backend.entity.Cart;
import com.example.ecommerce_backend.entity.CartItem;
import com.example.ecommerce_backend.entity.ProductVariant;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.CartItemRepository;
import com.example.ecommerce_backend.repository.CartRepository;
import com.example.ecommerce_backend.repository.ProductVariantRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.CartService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private static final int MAX_CART_QUANTITY = 100;

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository productVariantRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public CartResponse getCart() {

        User user = getCurrentUser();

        Cart cart = getOrCreateCart(user);

        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse addItem(CartItemRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Cart item request cannot be null");
        }

        if (request.getQuantity() == null
                || request.getQuantity() < 1) {

            throw new IllegalArgumentException(
                    "Quantity must be at least 1");
        }

        if (request.getQuantity() > MAX_CART_QUANTITY) {
            throw new IllegalArgumentException(
                    "Quantity cannot exceed " + MAX_CART_QUANTITY);
        }

        User user = getCurrentUser();

        Cart cart = getOrCreateCart(user);

        ProductVariant variant = productVariantRepository
                .findByIdAndActiveTrue(request.getProductVariantId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active product variant not found with id: "
                                        + request.getProductVariantId()));

        CartItem cartItem = cartItemRepository
                .findByCartIdAndProductVariantId(
                        cart.getId(),
                        variant.getId())
                .orElse(null);

        if (cartItem == null) {

            cartItem = CartItem.builder()
                    .cart(cart)
                    .productVariant(variant)
                    .quantity(request.getQuantity())
                    .build();

        } else {

            int newQuantity =
                    cartItem.getQuantity() + request.getQuantity();

            if (newQuantity > MAX_CART_QUANTITY) {
                throw new IllegalArgumentException(
                        "Cart item quantity cannot exceed "
                                + MAX_CART_QUANTITY);
            }

            cartItem.setQuantity(newQuantity);
        }

        cartItemRepository.save(cartItem);

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);

        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateItem(
            Long productVariantId,
            Integer quantity) {

        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException(
                    "Quantity must be at least 1");
        }

        if (quantity > MAX_CART_QUANTITY) {
            throw new IllegalArgumentException(
                    "Quantity cannot exceed " + MAX_CART_QUANTITY);
        }

        User user = getCurrentUser();

        Cart cart = getOrCreateCart(user);

        ProductVariant variant = productVariantRepository
                .findByIdAndActiveTrue(productVariantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active product variant not found with id: "
                                        + productVariantId));

        CartItem cartItem = cartItemRepository
                .findByCartIdAndProductVariantId(
                        cart.getId(),
                        variant.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart item not found"));

        cartItem.setQuantity(quantity);

        cartItemRepository.save(cartItem);

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);

        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public void removeItem(Long productVariantId) {

        User user = getCurrentUser();

        Cart cart = getOrCreateCart(user);

        CartItem cartItem = cartItemRepository
                .findByCartIdAndProductVariantId(
                        cart.getId(),
                        productVariantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart item not found"));

        cartItemRepository.delete(cartItem);

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
    }

    @Override
    @Transactional
    public void clearCart() {

        User user = getCurrentUser();

        Cart cart = getOrCreateCart(user);

        cartItemRepository.deleteByCartId(cart.getId());

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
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

    private Cart getOrCreateCart(User user) {

        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {

                    Cart cart = Cart.builder()
                            .user(user)
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build();

                    return cartRepository.save(cart);
                });
    }

    private CartResponse mapToResponse(Cart cart) {

        List<CartItemResponse> items = cartItemRepository
                .findByCartId(cart.getId())
                .stream()
                .map(this::mapItemToResponse)
                .toList();

        BigDecimal totalAmount = items.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .cartId(cart.getId())
                .userId(cart.getUser().getId())
                .items(items)
                .totalAmount(totalAmount)
                .build();
    }

    private CartItemResponse mapItemToResponse(
            CartItem cartItem) {

        ProductVariant variant = cartItem.getProductVariant();

        BigDecimal subtotal = variant.getPrice()
                .multiply(
                        BigDecimal.valueOf(cartItem.getQuantity()));

        return CartItemResponse.builder()
                .id(cartItem.getId())
                .productId(variant.getProduct().getId())
                .productVariantId(variant.getId())
                .sku(variant.getSku())
                .variantName(variant.getVariantName())
                .price(variant.getPrice())
                .quantity(cartItem.getQuantity())
                .subtotal(subtotal)
                .build();
    }
}