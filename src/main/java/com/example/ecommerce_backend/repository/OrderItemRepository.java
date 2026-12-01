package com.example.ecommerce_backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.ecommerce_backend.entity.OrderItem;
import com.example.ecommerce_backend.enums.OrderItemStatus;
import com.example.ecommerce_backend.enums.OrderStatus;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrderId(Long orderId);

    List<OrderItem> findByProductVariantId(Long productVariantId);

    List<OrderItem> findByOrderIdAndStatus(
            Long orderId,
            OrderItemStatus status
    );

    @Query("""
        SELECT CASE WHEN COUNT(oi) > 0 THEN true ELSE false END
        FROM OrderItem oi
        JOIN oi.order o
        JOIN oi.productVariant pv
        JOIN pv.product p
        WHERE o.user.id = :userId
          AND o.status = :orderStatus
          AND oi.status = :orderItemStatus
          AND p.id = :productId
    """)
    boolean existsPurchasedProduct(
            @Param("userId") Long userId,
            @Param("productId") Long productId,
            @Param("orderStatus") OrderStatus orderStatus,
            @Param("orderItemStatus") OrderItemStatus orderItemStatus
    );
}