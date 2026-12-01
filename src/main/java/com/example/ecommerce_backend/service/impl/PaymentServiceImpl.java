package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.PaymentCallbackRequest;
import com.example.ecommerce_backend.dto.PaymentRequest;
import com.example.ecommerce_backend.dto.PaymentResponse;
import com.example.ecommerce_backend.entity.Coupon;
import com.example.ecommerce_backend.entity.Inventory;
import com.example.ecommerce_backend.entity.Order;
import com.example.ecommerce_backend.entity.OrderItem;
import com.example.ecommerce_backend.entity.OrderStatusHistory;
import com.example.ecommerce_backend.entity.Payment;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.enums.OrderItemStatus;
import com.example.ecommerce_backend.enums.OrderStatus;
import com.example.ecommerce_backend.enums.PaymentStatus;
import com.example.ecommerce_backend.exception.DuplicatePaymentException;
import com.example.ecommerce_backend.exception.PaymentException;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.CouponRepository;
import com.example.ecommerce_backend.repository.InventoryRepository;
import com.example.ecommerce_backend.repository.OrderItemRepository;
import com.example.ecommerce_backend.repository.OrderRepository;
import com.example.ecommerce_backend.repository.OrderStatusHistoryRepository;
import com.example.ecommerce_backend.repository.PaymentRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.PaymentService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;

    @Override
    @Transactional
    public PaymentResponse initiatePayment(
            PaymentRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Payment request cannot be null");
        }

        validateOrderId(request.getOrderId());

        if (request.getPaymentMethod() == null) {
            throw new IllegalArgumentException(
                    "Payment method is required");
        }

        User user = getCurrentUser();

        /*
         * Lock the order first.
         *
         * This prevents two concurrent payment initiation
         * requests for the same order from both creating
         * payments.
         */
        Order order = orderRepository
                .findByIdForUpdate(request.getOrderId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + request.getOrderId()));

        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser()
                        .getId()
                        .equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to initiate payment for this order");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new PaymentException(
                    "Payment cannot be initiated for a cancelled order");
        }

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new PaymentException(
                    "Payment cannot be initiated for a delivered order");
        }

        /*
         * Payment should only be initiated for a pending order.
         */
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new PaymentException(
                    "Payment can only be initiated for a pending order");
        }

        /*
         * Because the order is locked, concurrent payment
         * initiation requests for this order are serialized.
         */
        Payment existingPayment = paymentRepository
                .findByOrderId(request.getOrderId())
                .orElse(null);

        if (existingPayment != null) {

            if (existingPayment.getStatus()
                    == PaymentStatus.SUCCESS) {

                throw new DuplicatePaymentException(
                        "Payment already completed for this order");
            }

            throw new PaymentException(
                    "Payment has already been initiated for this order");
        }

        LocalDateTime now = LocalDateTime.now();

        Payment payment = Payment.builder()
                .order(order)
                .transactionId(generateTransactionId())
                .amount(order.getTotalAmount())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .paymentDate(now)
                .updatedAt(now)
                .build();

        Payment savedPayment =
                paymentRepository.save(payment);

        return mapToResponse(savedPayment);
    }

    @Override
    @Transactional
    public PaymentResponse handlePaymentCallback(
            PaymentCallbackRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Payment callback request cannot be null");
        }

        validateTransactionId(
                request.getTransactionId());

        if (request.getStatus() == null) {
            throw new PaymentException(
                    "Payment callback status is required");
        }

        User currentUser = getCurrentUser();

        /*
         * First locate the payment without locking it.
         *
         * This gives us the order ID so that we can acquire
         * locks in the same order used by cancellation:
         *
         * Order -> Payment
         */
        Payment existingPayment = paymentRepository
                .findByTransactionId(
                        request.getTransactionId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found for transaction: "
                                        + request.getTransactionId()));

        if (existingPayment.getOrder() == null
                || existingPayment.getOrder().getId() == null) {

            throw new PaymentException(
                    "Payment is not associated with a valid order");
        }

        Long orderId =
                existingPayment.getOrder().getId();

        /*
         * Lock the order first.
         */
        Order order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        /*
         * Verify ownership before processing the callback.
         *
         * The current callback endpoint is authenticated,
         * therefore an authenticated user must not be able
         * to process another user's payment.
         */
        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser()
                        .getId()
                        .equals(currentUser.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to process this payment");
        }

        /*
         * Now lock the payment row.
         *
         * Any concurrent callback for this transaction
         * must wait until this transaction completes.
         */
        Payment payment = paymentRepository
                .findByTransactionIdForUpdate(
                        request.getTransactionId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found for transaction: "
                                        + request.getTransactionId()));

        /*
         * Idempotency:
         *
         * If another callback already completed this payment,
         * simply return the final state.
         */
        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.FAILED) {

            return mapToResponse(payment);
        }

        /*
         * Make sure the locked payment still belongs
         * to the locked order.
         */
        if (payment.getOrder() == null
                || payment.getOrder().getId() == null
                || !payment.getOrder()
                        .getId()
                        .equals(order.getId())) {

            throw new PaymentException(
                    "Payment and order relationship is invalid");
        }

        /*
         * A callback can only process a payment while
         * the order is still pending.
         *
         * This prevents a stale callback from changing
         * an order that has already progressed.
         */
        if (order.getStatus() != OrderStatus.PENDING) {

            throw new PaymentException(
                    "Payment callback cannot be processed for order status: "
                            + order.getStatus());
        }

        if (request.getStatus() == PaymentStatus.SUCCESS) {

            handlePaymentSuccess(
                    payment,
                    order);

        } else if (request.getStatus()
                == PaymentStatus.FAILED) {

            handlePaymentFailure(
                    payment,
                    order);

        } else {

            throw new PaymentException(
                    "Invalid payment callback status");
        }

        payment.setUpdatedAt(
                LocalDateTime.now());

        Payment updatedPayment =
                paymentRepository.save(payment);

        return mapToResponse(updatedPayment);
    }

    private void handlePaymentSuccess(
            Payment payment,
            Order order) {

        /*
         * A cancelled or otherwise non-pending order
         * must never be revived by a late callback.
         */
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new PaymentException(
                    "Payment cannot succeed because the order is not pending");
        }

        /*
         * Lock the coupon row before checking and
         * incrementing its usage count.
         */
        Coupon coupon = order.getCoupon();

        if (coupon != null) {

            Long couponId = coupon.getId();

            if (couponId == null) {
                throw new PaymentException(
                        "Order contains an invalid coupon");
            }

            coupon = couponRepository
                    .findByIdForUpdate(couponId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Coupon not found with id: "
                                            + couponId));

            int usedCount = coupon.getUsedCount() != null
                    ? coupon.getUsedCount()
                    : 0;

            if (usedCount < 0) {
                throw new PaymentException(
                        "Coupon usage count is invalid");
            }

            if (coupon.getUsageLimit() != null
                    && usedCount
                    >= coupon.getUsageLimit()) {

                throw new PaymentException(
                        "Coupon usage limit reached");
            }

            if (usedCount == Integer.MAX_VALUE) {
                throw new PaymentException(
                        "Coupon usage count exceeds the maximum allowed value");
            }

            coupon.setUsedCount(
                    usedCount + 1);

            couponRepository.save(coupon);
        }

        /*
         * Payment succeeded.
         */
        payment.setStatus(
                PaymentStatus.SUCCESS);

        LocalDateTime now =
                LocalDateTime.now();

        /*
         * Confirm the order.
         */
        order.setStatus(
                OrderStatus.CONFIRMED);

        order.setUpdatedAt(now);

        orderRepository.save(order);

        /*
         * Confirm all order items.
         */
        List<OrderItem> orderItems =
                orderItemRepository.findByOrderId(
                        order.getId());

        if (orderItems.isEmpty()) {
            throw new PaymentException(
                    "Payment cannot succeed because the order has no items");
        }

        for (OrderItem orderItem : orderItems) {

            if (orderItem.getStatus()
                    == OrderItemStatus.CANCELLED) {

                throw new PaymentException(
                        "Payment cannot succeed because an order item is already cancelled");
            }

            orderItem.setStatus(
                    OrderItemStatus.CONFIRMED);

            orderItemRepository.save(orderItem);
        }

        /*
         * Record order status history.
         */
        OrderStatusHistory history =
                OrderStatusHistory.builder()
                        .order(order)
                        .status(OrderStatus.CONFIRMED)
                        .changedAt(now)
                        .remarks("Payment successful")
                        .build();

        orderStatusHistoryRepository.save(history);
    }

    private void handlePaymentFailure(
            Payment payment,
            Order order) {

        LocalDateTime now =
                LocalDateTime.now();

        payment.setStatus(
                PaymentStatus.FAILED);

        /*
         * The callback method already verifies that the
         * order is PENDING.
         *
         * Therefore this flow owns the inventory restoration.
         */
        List<OrderItem> orderItems =
                orderItemRepository.findByOrderId(
                        order.getId());

        if (orderItems.isEmpty()) {
            throw new PaymentException(
                    "Payment failure cannot be processed because the order has no items");
        }

        /*
         * Lock inventory in the same consistent product-variant
         * order used by order placement and customer cancellation.
         *
         * This reduces deadlock risk when multiple orders contain
         * the same product variants.
         */
        orderItems.sort(
                Comparator.comparing(
                        item -> item.getProductVariant().getId()));

        /*
         * Cancel all order items and restore their quantities.
         */
        for (OrderItem orderItem : orderItems) {

            if (orderItem.getStatus()
                    == OrderItemStatus.CANCELLED) {

                continue;
            }

            Long productVariantId =
                    orderItem.getProductVariant().getId();

            if (productVariantId == null
                    || productVariantId < 1) {

                throw new PaymentException(
                        "Invalid product variant associated with order item");
            }

            int orderItemQuantity =
                    orderItem.getQuantity() != null
                            ? orderItem.getQuantity()
                            : 0;

            if (orderItemQuantity <= 0) {
                throw new PaymentException(
                        "Invalid order item quantity");
            }

            Inventory inventory =
                    inventoryRepository
                            .findByProductVariantIdForUpdate(
                                    productVariantId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Inventory not found for product variant: "
                                                    + productVariantId));

            int availableQuantity =
                    inventory.getAvailableQuantity() != null
                            ? inventory.getAvailableQuantity()
                            : 0;

            if ((long) availableQuantity
                    + orderItemQuantity
                    > Integer.MAX_VALUE) {

                throw new PaymentException(
                        "Inventory quantity exceeds the maximum allowed value");
            }

            inventory.setAvailableQuantity(
                    availableQuantity
                            + orderItemQuantity);

            inventoryRepository.save(inventory);

            orderItem.setStatus(
                    OrderItemStatus.CANCELLED);

            orderItemRepository.save(orderItem);
        }

        /*
         * Payment failed, so cancel the order.
         */
        order.setStatus(
                OrderStatus.CANCELLED);

        order.setUpdatedAt(now);

        orderRepository.save(order);

        /*
         * Record order status history.
         */
        OrderStatusHistory history =
                OrderStatusHistory.builder()
                        .order(order)
                        .status(OrderStatus.CANCELLED)
                        .changedAt(now)
                        .remarks("Payment failed")
                        .build();

        orderStatusHistoryRepository.save(history);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(
            Long orderId) {

        validateOrderId(orderId);

        User user = getCurrentUser();

        Payment payment =
                paymentRepository.findByOrderId(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Payment not found for order: "
                                                + orderId));

        if (payment.getOrder() == null
                || payment.getOrder().getUser() == null
                || payment.getOrder()
                        .getUser()
                        .getId() == null
                || !payment.getOrder()
                        .getUser()
                        .getId()
                        .equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to access this payment");
        }

        return mapToResponse(payment);
    }

    private void validateOrderId(
            Long orderId) {

        if (orderId == null
                || orderId < 1) {

            throw new IllegalArgumentException(
                    "Order id must be a positive number");
        }
    }

    private void validateTransactionId(
            String transactionId) {

        if (transactionId == null
                || transactionId.isBlank()) {

            throw new IllegalArgumentException(
                    "Transaction id is required");
        }

        if (transactionId.length() > 100) {

            throw new IllegalArgumentException(
                    "Transaction id must not exceed 100 characters");
        }
    }

    private String generateTransactionId() {

        return "TXN-"
                + UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 16)
                        .toUpperCase();
    }

    private PaymentResponse mapToResponse(
            Payment payment) {

        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(
                        payment.getOrder().getId())
                .transactionId(
                        payment.getTransactionId())
                .amount(payment.getAmount())
                .paymentMethod(
                        payment.getPaymentMethod())
                .status(payment.getStatus())
                .paymentDate(payment.getPaymentDate())
                .updatedAt(payment.getUpdatedAt())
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

        return userRepository
                .findByEmail(
                        authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }
}