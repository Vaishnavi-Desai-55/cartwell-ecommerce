package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.PaymentCallbackRequest;
import com.example.ecommerce_backend.dto.PaymentRequest;
import com.example.ecommerce_backend.dto.PaymentResponse;

public interface PaymentService {

    PaymentResponse initiatePayment(PaymentRequest request);

    PaymentResponse handlePaymentCallback(PaymentCallbackRequest request);

    PaymentResponse getPaymentByOrderId(Long orderId);
}