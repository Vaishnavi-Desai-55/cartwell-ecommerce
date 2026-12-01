package com.example.ecommerce_backend.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {

    private Long id;
    private String orderNumber;
    private Long userId;
    private String status;

    private BigDecimal totalAmount;
    private String couponCode;
    private BigDecimal discountAmount;

    private LocalDateTime orderDate;
    private LocalDateTime updatedAt;
    private String shippingAddress;
    private String contactNumber;

    private List<OrderItemResponse> items;
}