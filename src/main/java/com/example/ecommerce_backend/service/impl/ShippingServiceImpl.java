package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.ShippingRequest;
import com.example.ecommerce_backend.dto.ShippingResponse;
import com.example.ecommerce_backend.entity.Order;
import com.example.ecommerce_backend.entity.OrderItem;
import com.example.ecommerce_backend.entity.OrderStatusHistory;
import com.example.ecommerce_backend.entity.Shipping;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.enums.OrderItemStatus;
import com.example.ecommerce_backend.enums.OrderStatus;
import com.example.ecommerce_backend.enums.ShippingStatus;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.OrderItemRepository;
import com.example.ecommerce_backend.repository.OrderRepository;
import com.example.ecommerce_backend.repository.OrderStatusHistoryRepository;
import com.example.ecommerce_backend.repository.ShippingRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.ShippingService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShippingServiceImpl implements ShippingService {

    private final ShippingRepository shippingRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public ShippingResponse createShipping(
            Long orderId,
            ShippingRequest request) {

        validateOrderId(orderId);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Shipping request cannot be null");
        }

        validateShippingAddress(
                request.getShippingAddress());

        validateContactNumber(
                request.getContactNumber());

        /*
         * Lock the order before checking its status and
         * creating the one-to-one shipping record.
         */
        Order order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        /*
         * Customers can create shipping only for
         * their own orders.
         */
        validateOrderOwnership(order);

        /*
         * Shipping should be created only for
         * a confirmed order.
         */
        if (order.getStatus() != OrderStatus.CONFIRMED
        && order.getStatus() != OrderStatus.PROCESSING) {
    throw new IllegalArgumentException(
            "Shipping can be created only for a confirmed or processing order");
}

        /*
         * Prevent duplicate shipping records.
         */
        if (shippingRepository.existsByOrderId(orderId)) {

            throw new IllegalArgumentException(
                    "Shipping already exists for this order");
        }

        LocalDateTime now = LocalDateTime.now();

        Shipping shipping = Shipping.builder()
                .order(order)
                .shippingAddress(
                        request.getShippingAddress().trim())
                .contactNumber(
                        request.getContactNumber().trim())
                .status(ShippingStatus.PENDING)
                .trackingNumber(null)
                .shippedAt(null)
                .deliveredAt(null)
                .updatedAt(now)
                .build();

        Shipping savedShipping =
                shippingRepository.save(shipping);

        return mapToResponse(savedShipping);
    }

    @Override
    @Transactional(readOnly = true)
    public ShippingResponse getShippingByOrderId(
            Long orderId) {

        validateOrderId(orderId);

        Order order = orderRepository
                .findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        validateOrderOwnership(order);

        Shipping shipping =
                shippingRepository.findByOrderId(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Shipping not found for order id: "
                                                + orderId));

        return mapToResponse(shipping);
    }

    @Override
    @Transactional(readOnly = true)
    public ShippingResponse getShippingById(Long id) {

        validateShippingId(id);

        Shipping shipping =
                shippingRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Shipping not found with id: "
                                                + id));

        validateOrderOwnership(
                shipping.getOrder());

        return mapToResponse(shipping);
    }

    @Override
    @Transactional
    public ShippingResponse updateShippingStatus(
            Long id,
            String status) {

        validateShippingId(id);

        if (status == null
                || status.isBlank()) {

            throw new IllegalArgumentException(
                    "Shipping status is required");
        }

        /*
         * Get the shipping record first so we know
         * which order must be locked.
         */
        Shipping existingShipping =
                shippingRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Shipping not found with id: "
                                                + id));

        Long orderId =
                existingShipping.getOrder().getId();

        /*
         * Lock the order before changing shipping status.
         * This serializes shipping and order state changes.
         */
        Order order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        Shipping shipping =
                shippingRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Shipping not found with id: "
                                                + id));

        ShippingStatus newStatus;

        try {

            newStatus =
                    ShippingStatus.valueOf(
                            status.trim().toUpperCase());

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "Invalid shipping status: "
                            + status);
        }

        ShippingStatus currentStatus =
                shipping.getStatus();

        /*
         * Prevent invalid backward status changes.
         */
        if (!isValidStatusTransition(
                currentStatus,
                newStatus)) {

            throw new IllegalArgumentException(
                    "Invalid shipping status transition from "
                            + currentStatus
                            + " to "
                            + newStatus);
        }

        /*
         * Shipping is created only after the order becomes
         * CONFIRMED, which means payment has already succeeded.
         *
         * There is currently no refund workflow in the system.
         * Therefore shipping cancellation must not be allowed,
         * otherwise the order could become CANCELLED while its
         * successful payment remains active.
         */
        if (newStatus == ShippingStatus.CANCELLED) {

            throw new IllegalArgumentException(
                    "Shipping cancellation is not supported after order confirmation");
        }

        LocalDateTime now =
                LocalDateTime.now();

        /*
         * PENDING -> SHIPPED
         *
         * Order:
         * CONFIRMED -> SHIPPED
         *
         * Order items:
         * CONFIRMED -> SHIPPED
         */
        if (newStatus == ShippingStatus.SHIPPED) {

    if (order.getStatus() != OrderStatus.CONFIRMED
            && order.getStatus() != OrderStatus.PROCESSING) {

        throw new IllegalArgumentException(
                "Order must be CONFIRMED or PROCESSING before shipping");
    }

    order.setStatus(
            OrderStatus.SHIPPED);

    order.setUpdatedAt(now);

    updateOrderItemsStatus(
            order.getId(),
            OrderItemStatus.SHIPPED);

    saveOrderStatusHistory(
            order,
            OrderStatus.SHIPPED,
            now,
            "Order shipped");
}

        /*
         * SHIPPED -> OUT_FOR_DELIVERY
         *
         * Order:
         * SHIPPED -> OUT_FOR_DELIVERY
         */
        if (newStatus
                == ShippingStatus.OUT_FOR_DELIVERY) {

            if (order.getStatus()
                    != OrderStatus.SHIPPED) {

                throw new IllegalArgumentException(
                        "Order must be SHIPPED before it can be out for delivery");
            }

            order.setStatus(
                    OrderStatus.OUT_FOR_DELIVERY);

            order.setUpdatedAt(now);

            saveOrderStatusHistory(
                    order,
                    OrderStatus.OUT_FOR_DELIVERY,
                    now,
                    "Order is out for delivery");
        }

        /*
         * OUT_FOR_DELIVERY -> DELIVERED
         *
         * Order:
         * OUT_FOR_DELIVERY -> DELIVERED
         *
         * Order items:
         * SHIPPED -> DELIVERED
         */
        if (newStatus
                == ShippingStatus.DELIVERED) {

            if (order.getStatus()
                    != OrderStatus.OUT_FOR_DELIVERY) {

                throw new IllegalArgumentException(
                        "Order must be OUT_FOR_DELIVERY before delivery");
            }

            order.setStatus(
                    OrderStatus.DELIVERED);

            order.setUpdatedAt(now);

            updateOrderItemsStatus(
                    order.getId(),
                    OrderItemStatus.DELIVERED);

            saveOrderStatusHistory(
                    order,
                    OrderStatus.DELIVERED,
                    now,
                    "Order delivered");
        }

        /*
         * Set shipping timestamps.
         */
        if (newStatus == ShippingStatus.SHIPPED
                && shipping.getShippedAt() == null) {

            shipping.setShippedAt(now);
        }

        if (newStatus == ShippingStatus.DELIVERED
                && shipping.getDeliveredAt() == null) {

            shipping.setDeliveredAt(now);
        }

        shipping.setStatus(newStatus);
        shipping.setUpdatedAt(now);

        orderRepository.save(order);

        Shipping updatedShipping =
                shippingRepository.save(shipping);

        return mapToResponse(updatedShipping);
    }

    @Override
    @Transactional
    public ShippingResponse updateTrackingNumber(
            Long id,
            String trackingNumber) {

        validateShippingId(id);

        if (trackingNumber == null
                || trackingNumber.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Tracking number is required");
        }

        String normalizedTrackingNumber =
                trackingNumber.trim();

        if (normalizedTrackingNumber.length() > 100) {

            throw new IllegalArgumentException(
                    "Tracking number must not exceed 100 characters");
        }

        Shipping existingShipping =
                shippingRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Shipping not found with id: "
                                                + id));

        Long orderId =
                existingShipping.getOrder().getId();

        /*
         * Lock the related order so tracking updates
         * are serialized with shipping/order updates.
         */
        orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        Shipping shipping =
                shippingRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Shipping not found with id: "
                                                + id));

        /*
         * Tracking number should not be changed after
         * delivery or cancellation.
         */
        if (shipping.getStatus()
                == ShippingStatus.DELIVERED) {

            throw new IllegalArgumentException(
                    "Tracking number cannot be changed after delivery");
        }

        if (shipping.getStatus()
                == ShippingStatus.CANCELLED) {

            throw new IllegalArgumentException(
                    "Tracking number cannot be changed for cancelled shipping");
        }

        shipping.setTrackingNumber(
                normalizedTrackingNumber);

        shipping.setUpdatedAt(
                LocalDateTime.now());

        Shipping updatedShipping =
                shippingRepository.save(shipping);

        return mapToResponse(updatedShipping);
    }

    private boolean isValidStatusTransition(
            ShippingStatus current,
            ShippingStatus next) {

        if (current == next) {
            return false;
        }

        return switch (current) {

            case PENDING ->
                    next == ShippingStatus.SHIPPED;

            case SHIPPED ->
                    next == ShippingStatus.OUT_FOR_DELIVERY;

            case OUT_FOR_DELIVERY ->
                    next == ShippingStatus.DELIVERED;

            case DELIVERED,
                    CANCELLED ->
                    false;
        };
    }

    private void updateOrderItemsStatus(
            Long orderId,
            OrderItemStatus newStatus) {

        List<OrderItem> orderItems =
                orderItemRepository
                        .findByOrderId(orderId);

        if (orderItems.isEmpty()) {

            throw new IllegalArgumentException(
                    "Order cannot progress without order items");
        }

        for (OrderItem item : orderItems) {

            if (item.getStatus()
                    == OrderItemStatus.CANCELLED) {

                throw new IllegalArgumentException(
                        "Cancelled order item cannot progress with shipping");
            }

            item.setStatus(newStatus);
        }

        orderItemRepository.saveAll(orderItems);
    }

    private void saveOrderStatusHistory(
            Order order,
            OrderStatus status,
            LocalDateTime changedAt,
            String remarks) {

        OrderStatusHistory history =
                OrderStatusHistory.builder()
                        .order(order)
                        .status(status)
                        .changedAt(changedAt)
                        .remarks(remarks)
                        .build();

        orderStatusHistoryRepository.save(history);
    }

    private void validateOrderOwnership(
            Order order) {

        User currentUser =
                getCurrentUser();

        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser()
                        .getId()
                        .equals(currentUser.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to access this shipping information");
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

        return userRepository
                .findByEmail(
                        authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }

    private void validateOrderId(Long orderId) {

        if (orderId == null
                || orderId < 1) {

            throw new IllegalArgumentException(
                    "Order id must be a positive number");
        }
    }

    private void validateShippingId(Long id) {

        if (id == null
                || id < 1) {

            throw new IllegalArgumentException(
                    "Shipping id must be a positive number");
        }
    }

    private void validateShippingAddress(
            String shippingAddress) {

        if (shippingAddress == null
                || shippingAddress.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Shipping address is required");
        }

        if (shippingAddress.trim().length() > 1000) {

            throw new IllegalArgumentException(
                    "Shipping address must not exceed 1000 characters");
        }
    }

    private void validateContactNumber(
            String contactNumber) {

        if (contactNumber == null
                || contactNumber.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Contact number is required");
        }

        if (contactNumber.trim().length() > 20) {

            throw new IllegalArgumentException(
                    "Contact number must not exceed 20 characters");
        }
    }

    private ShippingResponse mapToResponse(
            Shipping shipping) {

        return ShippingResponse.builder()
                .id(shipping.getId())
                .orderId(
                        shipping.getOrder().getId())
                .orderNumber(
                        shipping.getOrder()
                                .getOrderNumber())
                .shippingAddress(
                        shipping.getShippingAddress())
                .contactNumber(
                        shipping.getContactNumber())
                .status(
                        shipping.getStatus().name())
                .trackingNumber(
                        shipping.getTrackingNumber())
                .shippedAt(
                        shipping.getShippedAt())
                .deliveredAt(
                        shipping.getDeliveredAt())
                .updatedAt(
                        shipping.getUpdatedAt())
                .build();
    }
}