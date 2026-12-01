package com.example.ecommerce_backend.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShippingResponse {

    private Long id;

    private Long orderId;

    private String orderNumber;

    private String shippingAddress;

    private String contactNumber;

    private String status;

    private String trackingNumber;

    private LocalDateTime shippedAt;

    private LocalDateTime deliveredAt;

    private LocalDateTime updatedAt;
}