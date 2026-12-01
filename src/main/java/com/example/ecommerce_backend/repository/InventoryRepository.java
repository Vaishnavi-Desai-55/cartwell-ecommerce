package com.example.ecommerce_backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.ecommerce_backend.entity.Inventory;

import jakarta.persistence.LockModeType;

public interface InventoryRepository
        extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProductVariantId(
            Long productVariantId);

    boolean existsByProductVariantId(
            Long productVariantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i
            FROM Inventory i
            WHERE i.productVariant.id = :productVariantId
            """)
    Optional<Inventory> findByProductVariantIdForUpdate(
            @Param("productVariantId")
            Long productVariantId);
}