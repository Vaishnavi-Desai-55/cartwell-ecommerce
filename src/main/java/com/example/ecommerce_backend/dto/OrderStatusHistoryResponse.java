package com.example.ecommerce_backend.dto;

import com.example.ecommerce_backend.enums.OrderStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderStatusHistoryResponse {

    private Long id;
    private Long orderId;
    private OrderStatus status;
    private LocalDateTime changedAt;
    private String remarks;
}