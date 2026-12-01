package com.example.ecommerce_backend.repository;

import com.example.ecommerce_backend.entity.Address;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressRepository
        extends JpaRepository<Address, Long> {

    List<Address> findByUserId(Long userId);

    Optional<Address> findByIdAndUserId(
            Long id,
            Long userId);

    boolean existsByUserIdAndIsDefaultTrue(
            Long userId);

    Optional<Address> findByUserIdAndIsDefaultTrue(
            Long userId);
}