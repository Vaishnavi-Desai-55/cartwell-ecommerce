package com.example.ecommerce_backend.controller;

import com.example.ecommerce_backend.dto.OrderStatusHistoryResponse;
import com.example.ecommerce_backend.dto.OrderTrackingResponse;
import com.example.ecommerce_backend.service.OrderTrackingService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderTrackingController {

    private final OrderTrackingService orderTrackingService;

    @GetMapping("/{orderId}/tracking")
    public ResponseEntity<OrderTrackingResponse> getOrderTracking(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                orderTrackingService
                        .getOrderTracking(orderId));
    }

    @GetMapping("/{orderId}/history")
    public ResponseEntity<List<OrderStatusHistoryResponse>>
    getOrderStatusHistory(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                orderTrackingService
                        .getOrderStatusHistory(orderId));
    }
}