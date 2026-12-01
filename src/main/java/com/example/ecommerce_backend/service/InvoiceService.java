package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.InvoiceResponse;

public interface InvoiceService {

    InvoiceResponse generateInvoice(Long orderId);

    InvoiceResponse getInvoiceByOrderId(Long orderId);
}