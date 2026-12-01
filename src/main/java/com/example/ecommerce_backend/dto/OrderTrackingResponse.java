package com.example.ecommerce_backend.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderTrackingResponse {

    private Long orderId;
    private String orderNumber;
    private String currentStatus;
    private LocalDateTime lastUpdated;
}