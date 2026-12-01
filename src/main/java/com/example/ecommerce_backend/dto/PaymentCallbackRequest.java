package com.example.ecommerce_backend.dto;

import com.example.ecommerce_backend.enums.PaymentStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCallbackRequest {

    @NotBlank(message = "Transaction ID is required")
    @Size(
            max = 100,
            message = "Transaction ID must not exceed 100 characters"
    )
    private String transactionId;

    @NotNull(message = "Payment status is required")
    private PaymentStatus status;
}