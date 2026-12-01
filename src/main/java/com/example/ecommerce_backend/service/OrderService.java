package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.OrderRequest;
import com.example.ecommerce_backend.dto.OrderResponse;

import com.example.ecommerce_backend.enums.OrderStatus;

import java.util.List;

public interface OrderService {

    OrderResponse placeOrder(OrderRequest request);

    OrderResponse getOrderById(Long id);

    OrderResponse getOrderByNumber(String orderNumber);

    List<OrderResponse> getMyOrders();

    OrderResponse cancelOrder(Long orderId);

    List<OrderResponse> getAllOrders();

List<OrderResponse> getOrdersByStatus(
        OrderStatus status);

OrderResponse updateOrderStatus(
        Long orderId,
        OrderStatus status);
}