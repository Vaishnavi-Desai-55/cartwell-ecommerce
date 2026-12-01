package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.InvoiceResponse;
import com.example.ecommerce_backend.entity.Invoice;
import com.example.ecommerce_backend.entity.Order;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.enums.OrderStatus;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.InvoiceRepository;
import com.example.ecommerce_backend.repository.OrderRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.InvoiceService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public InvoiceResponse generateInvoice(Long orderId) {

        validateOrderId(orderId);

        User user = getCurrentUser();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: " + orderId));

        /*
         * Users can generate invoices only for their own orders.
         */
        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser().getId().equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to generate this invoice");
        }

        /*
         * An invoice should not be generated for an unpaid,
         * cancelled, or otherwise incomplete order.
         */
        if (order.getStatus() == null
                || order.getStatus() == OrderStatus.PENDING
                || order.getStatus() == OrderStatus.CANCELLED) {

            throw new IllegalArgumentException(
                    "Invoice cannot be generated for an incomplete or cancelled order");
        }

        /*
         * Invoice generation is idempotent.
         * If an invoice already exists, return it.
         */
        Invoice existingInvoice =
                invoiceRepository.findByOrderId(orderId)
                        .orElse(null);

        if (existingInvoice != null) {
            return mapToResponse(existingInvoice);
        }

        if (order.getTotalAmount() == null
                || order.getTotalAmount().signum() < 0) {

            throw new IllegalArgumentException(
                    "Order total amount is invalid");
        }

        Invoice invoice = Invoice.builder()
                .order(order)
                .invoiceNumber(generateInvoiceNumber())
                .amount(order.getTotalAmount())
                .generatedAt(LocalDateTime.now())
                .billingAddress(order.getShippingAddress())
                .build();

        Invoice savedInvoice =
                invoiceRepository.save(invoice);

        return mapToResponse(savedInvoice);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByOrderId(Long orderId) {

        validateOrderId(orderId);

        User user = getCurrentUser();

        Invoice invoice = invoiceRepository
                .findByOrderId(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Invoice not found for order: "
                                        + orderId));

        /*
         * Users can access only invoices belonging
         * to their own orders.
         */
        if (invoice.getOrder() == null
                || invoice.getOrder().getUser() == null
                || invoice.getOrder().getUser().getId() == null
                || !invoice.getOrder()
                        .getUser()
                        .getId()
                        .equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to access this invoice");
        }

        return mapToResponse(invoice);
    }

    private void validateOrderId(Long orderId) {

        if (orderId == null || orderId < 1) {
            throw new IllegalArgumentException(
                    "Order id must be a positive number");
        }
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

    private String generateInvoiceNumber() {

        return "INV-"
                + UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 12)
                        .toUpperCase();
    }

    private InvoiceResponse mapToResponse(
            Invoice invoice) {

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .orderId(invoice.getOrder().getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .amount(invoice.getAmount())
                .generatedAt(invoice.getGeneratedAt())
                .billingAddress(invoice.getBillingAddress())
                .build();
    }
}