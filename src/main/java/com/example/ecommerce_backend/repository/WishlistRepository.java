package com.example.ecommerce_backend.repository;

import com.example.ecommerce_backend.entity.Wishlist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository
        extends JpaRepository<Wishlist, Long> {

    List<Wishlist> findByUserId(Long userId);

    Optional<Wishlist> findByUserIdAndProductVariantId(
            Long userId,
            Long productVariantId);

    boolean existsByUserIdAndProductVariantId(
            Long userId,
            Long productVariantId);

    void deleteByUserIdAndProductVariantId(
            Long userId,
            Long productVariantId);
}