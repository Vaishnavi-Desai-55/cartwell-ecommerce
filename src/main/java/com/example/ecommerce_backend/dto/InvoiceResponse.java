package com.example.ecommerce_backend.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceResponse {

    private Long id;
    private Long orderId;
    private String invoiceNumber;
    private BigDecimal amount;
    private LocalDateTime generatedAt;
    private String billingAddress;
}