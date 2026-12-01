package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.OrderStatusHistoryResponse;
import com.example.ecommerce_backend.dto.OrderTrackingResponse;
import com.example.ecommerce_backend.entity.Order;
import com.example.ecommerce_backend.entity.OrderStatusHistory;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.OrderRepository;
import com.example.ecommerce_backend.repository.OrderStatusHistoryRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.OrderTrackingService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderTrackingServiceImpl
        implements OrderTrackingService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public OrderTrackingResponse getOrderTracking(
            Long orderId) {

        validateOrderId(orderId);

        User user = getCurrentUser();

        Order order = orderRepository
                .findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser()
                        .getId()
                        .equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to access this order tracking");
        }

        if (order.getStatus() == null) {
            throw new IllegalStateException(
                    "Order has no status");
        }

        return OrderTrackingResponse.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .currentStatus(order.getStatus().name())
                .lastUpdated(order.getUpdatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse>
    getOrderStatusHistory(Long orderId) {

        validateOrderId(orderId);

        User user = getCurrentUser();

        Order order = orderRepository
                .findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser()
                        .getId()
                        .equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to access this order history");
        }

        return orderStatusHistoryRepository
                .findByOrderIdOrderByChangedAtAsc(orderId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private void validateOrderId(Long orderId) {

        if (orderId == null || orderId < 1) {
            throw new IllegalArgumentException(
                    "Order id must be a positive number");
        }
    }

    private OrderStatusHistoryResponse mapToResponse(
            OrderStatusHistory history) {

        return OrderStatusHistoryResponse.builder()
                .id(history.getId())
                .orderId(history.getOrder().getId())
                .status(history.getStatus())
                .changedAt(history.getChangedAt())
                .remarks(history.getRemarks())
                .build();
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new UnauthorizedException(
                    "User is not authenticated");
        }

        String email = authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }
}