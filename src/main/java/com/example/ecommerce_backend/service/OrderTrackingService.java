package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.OrderStatusHistoryResponse;
import com.example.ecommerce_backend.dto.OrderTrackingResponse;

import java.util.List;

public interface OrderTrackingService {

    OrderTrackingResponse getOrderTracking(Long orderId);

    List<OrderStatusHistoryResponse> getOrderStatusHistory(Long orderId);
}