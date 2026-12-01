package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.ShippingRequest;
import com.example.ecommerce_backend.dto.ShippingResponse;

public interface ShippingService {

    ShippingResponse createShipping(Long orderId, ShippingRequest request);

    ShippingResponse getShippingByOrderId(Long orderId);

    ShippingResponse getShippingById(Long id);

    ShippingResponse updateShippingStatus(
            Long id,
            String status
    );

    ShippingResponse updateTrackingNumber(
            Long id,
            String trackingNumber
    );
}