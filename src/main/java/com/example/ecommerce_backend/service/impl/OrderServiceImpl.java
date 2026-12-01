package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.OrderItemResponse;
import com.example.ecommerce_backend.dto.OrderRequest;
import com.example.ecommerce_backend.dto.OrderResponse;
import com.example.ecommerce_backend.entity.Cart;
import com.example.ecommerce_backend.entity.CartItem;
import com.example.ecommerce_backend.entity.Coupon;
import com.example.ecommerce_backend.entity.Inventory;
import com.example.ecommerce_backend.entity.Order;
import com.example.ecommerce_backend.entity.OrderItem;
import com.example.ecommerce_backend.entity.OrderStatusHistory;
import com.example.ecommerce_backend.entity.ProductVariant;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.enums.DiscountType;
import com.example.ecommerce_backend.enums.OrderItemStatus;
import com.example.ecommerce_backend.enums.OrderStatus;
import com.example.ecommerce_backend.enums.PaymentStatus;
import com.example.ecommerce_backend.enums.Role;
import com.example.ecommerce_backend.exception.InsufficientStockException;
import com.example.ecommerce_backend.exception.InvalidOrderException;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.CartItemRepository;
import com.example.ecommerce_backend.repository.CartRepository;
import com.example.ecommerce_backend.repository.CouponRepository;
import com.example.ecommerce_backend.repository.InventoryRepository;
import com.example.ecommerce_backend.repository.OrderItemRepository;
import com.example.ecommerce_backend.repository.OrderRepository;
import com.example.ecommerce_backend.repository.OrderStatusHistoryRepository;
import com.example.ecommerce_backend.repository.PaymentRepository;
import com.example.ecommerce_backend.repository.ShippingRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.OrderService;
import com.example.ecommerce_backend.service.ShippingService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final PaymentRepository paymentRepository;
    private final ShippingRepository shippingRepository;
    private final ShippingService shippingService;

    @Override
    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {

        if (request == null) {
            throw new InvalidOrderException(
                    "Order request cannot be null");
        }

        validateOrderRequest(request);

        User user = getCurrentUser();

        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new InvalidOrderException(
                                "Cart not found"));

        List<CartItem> cartItems =
                cartItemRepository.findByCartId(cart.getId());

        if (cartItems.isEmpty()) {
            throw new InvalidOrderException(
                    "Cannot place order with an empty cart");
        }

        /*
         * Validate all cart items before changing inventory.
         */
        for (CartItem cartItem : cartItems) {

            if (cartItem.getQuantity() == null
                    || cartItem.getQuantity() <= 0) {

                throw new InvalidOrderException(
                        "Invalid cart quantity for product variant: "
                                + cartItem.getProductVariant().getId());
            }

            ProductVariant variant =
                    cartItem.getProductVariant();

            if (!Boolean.TRUE.equals(variant.getActive())) {
                throw new InvalidOrderException(
                        "Product variant is inactive: "
                                + variant.getSku());
            }

            if (variant.getPrice() == null
                    || variant.getPrice()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                throw new InvalidOrderException(
                        "Invalid price for SKU: "
                                + variant.getSku());
            }
        }

        /*
         * Consistent lock acquisition order prevents unnecessary
         * deadlock risk when multiple orders contain the same
         * variants.
         */
        cartItems.sort(
                Comparator.comparing(
                        item -> item.getProductVariant().getId()));

        BigDecimal originalAmount = BigDecimal.ZERO;

        /*
         * Lock inventory rows before checking stock.
         */
        List<Inventory> lockedInventories =
                new ArrayList<>();

        for (CartItem cartItem : cartItems) {

            ProductVariant variant =
                    cartItem.getProductVariant();

            Inventory inventory =
                    inventoryRepository
                            .findByProductVariantIdForUpdate(
                                    variant.getId())
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Inventory not found for product variant: "
                                                    + variant.getId()));

            int availableQuantity =
                    inventory.getAvailableQuantity() != null
                            ? inventory.getAvailableQuantity()
                            : 0;

            if (availableQuantity
                    < cartItem.getQuantity()) {

                throw new InsufficientStockException(
                        "Insufficient stock for SKU: "
                                + variant.getSku());
            }

            lockedInventories.add(inventory);

            BigDecimal subtotal =
                    variant.getPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            cartItem.getQuantity()));

            originalAmount =
                    originalAmount.add(subtotal);
        }

        /*
         * Coupon processing.
         */
        Coupon coupon = null;
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal finalAmount = originalAmount;

        if (request.getCouponCode() != null
                && !request.getCouponCode().trim().isEmpty()) {

            String couponCode =
                    request.getCouponCode()
                            .trim()
                            .toUpperCase();

            coupon = couponRepository
                    .findByCode(couponCode)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Coupon not found"));

            validateCouponForOrder(
                    coupon,
                    originalAmount);

            discountAmount =
                    calculateDiscount(
                            coupon,
                            originalAmount);

            finalAmount =
                    originalAmount.subtract(
                            discountAmount);
        }

        LocalDateTime now = LocalDateTime.now();

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .user(user)
                .status(OrderStatus.PENDING)
                .totalAmount(finalAmount)
                .coupon(coupon)
                .discountAmount(discountAmount)
                .orderDate(now)
                .updatedAt(now)
                .shippingAddress(request.getShippingAddress().trim())
                .contactNumber(request.getContactNumber().trim())
                .build();

        Order savedOrder =
                orderRepository.save(order);

        for (int i = 0;
             i < cartItems.size();
             i++) {

            CartItem cartItem = cartItems.get(i);

            ProductVariant variant =
                    cartItem.getProductVariant();

            Inventory inventory =
                    lockedInventories.get(i);

            int availableQuantity =
                    inventory.getAvailableQuantity();

            int orderedQuantity =
                    cartItem.getQuantity();

            if (availableQuantity < orderedQuantity) {
                throw new InsufficientStockException(
                        "Insufficient stock for SKU: "
                                + variant.getSku());
            }

            inventory.setAvailableQuantity(
                    availableQuantity - orderedQuantity);

            inventoryRepository.save(inventory);

            BigDecimal subtotal =
                    variant.getPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            orderedQuantity));

            OrderItem orderItem =
                    OrderItem.builder()
                            .order(savedOrder)
                            .productVariant(variant)
                            .quantity(orderedQuantity)
                            .unitPrice(variant.getPrice())
                            .subtotal(subtotal)
                            .status(OrderItemStatus.PENDING)
                            .build();

            orderItemRepository.save(orderItem);
        }

        OrderStatusHistory history =
                OrderStatusHistory.builder()
                        .order(savedOrder)
                        .status(OrderStatus.PENDING)
                        .changedAt(now)
                        .remarks("Order placed")
                        .build();

        orderStatusHistoryRepository.save(history);

        cartItemRepository.deleteByCartId(
                cart.getId());

        return mapToResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {

        validateOrderId(id);

        User user = getCurrentUser();

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: " + id));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException(
                    "You are not authorized to access this order");
        }

        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(
            String orderNumber) {

        if (orderNumber == null
                || orderNumber.isBlank()) {

            throw new InvalidOrderException(
                    "Order number is required");
        }

        User user = getCurrentUser();

        Order order = orderRepository
                .findByOrderNumber(orderNumber.trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with number: "
                                        + orderNumber));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException(
                    "You are not authorized to access this order");
        }

        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders() {

        User user = getCurrentUser();

        return orderRepository.findByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long orderId) {

        validateOrderId(orderId);

        User user = getCurrentUser();

        /*
         * Pessimistic lock prevents concurrent payment/cancellation
         * operations from modifying the same order simultaneously.
         */
        Order order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: "
                                        + orderId));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException(
                    "You are not authorized to cancel this order");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderException(
                    "Order is already cancelled");
        }

        /*
         * Customers can cancel only PENDING orders.
         *
         * Once payment succeeds, the order becomes CONFIRMED.
         * There is currently no refund workflow.
         */
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderException(
                    "Order cannot be cancelled at this stage");
        }

        /*
         * An initiated payment means the payment flow has started.
         * Cancellation is blocked to avoid a later callback
         * conflicting with the cancellation workflow.
         */
        if (paymentRepository.findByOrderId(order.getId())
                .isPresent()) {

            throw new InvalidOrderException(
                    "Order cannot be cancelled after payment has been initiated");
        }

        List<OrderItem> orderItems =
                orderItemRepository.findByOrderId(order.getId());

        /*
         * Lock inventory in a consistent product-variant order.
         */
        orderItems.sort(
                Comparator.comparing(
                        item -> item.getProductVariant().getId()));

        for (OrderItem item : orderItems) {

            if (item.getStatus()
                    == OrderItemStatus.CANCELLED) {

                continue;
            }

            Inventory inventory =
                    inventoryRepository
                            .findByProductVariantIdForUpdate(
                                    item.getProductVariant().getId())
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Inventory not found for product variant: "
                                                    + item.getProductVariant().getId()));

            int availableQuantity =
                    inventory.getAvailableQuantity() != null
                            ? inventory.getAvailableQuantity()
                            : 0;

            int orderQuantity =
                    item.getQuantity();

            if ((long) availableQuantity
                    + orderQuantity > Integer.MAX_VALUE) {

                throw new InvalidOrderException(
                        "Inventory quantity exceeds the maximum allowed value");
            }

            inventory.setAvailableQuantity(
                    availableQuantity + orderQuantity);

            inventoryRepository.save(inventory);

            item.setStatus(
                    OrderItemStatus.CANCELLED);

            orderItemRepository.save(item);
        }

        LocalDateTime now = LocalDateTime.now();

        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(now);

        Order updatedOrder =
                orderRepository.save(order);

        OrderStatusHistory history =
                OrderStatusHistory.builder()
                        .order(updatedOrder)
                        .status(OrderStatus.CANCELLED)
                        .changedAt(now)
                        .remarks("Order cancelled by customer")
                        .build();

        orderStatusHistoryRepository.save(history);

        return mapToResponse(updatedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {

        User user = getCurrentUser();

        if (user.getRole() != Role.ADMIN) {
            throw new UnauthorizedException(
                    "Only administrators can view all orders");
        }

        return orderRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByStatus(
            OrderStatus status) {

        User user = getCurrentUser();

        if (user.getRole() != Role.ADMIN) {
            throw new UnauthorizedException(
                    "Only administrators can filter orders");
        }

        if (status == null) {
            throw new InvalidOrderException(
                    "Order status is required");
        }

        return orderRepository.findByStatus(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus status) {

        validateOrderId(orderId);

        User user = getCurrentUser();

        if (user.getRole() != Role.ADMIN) {
            throw new UnauthorizedException(
                    "Only administrators can update order status");
        }

        if (status == null) {
            throw new InvalidOrderException(
                    "Order status is required");
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: " + orderId));

        OrderStatus currentStatus =
                order.getStatus();

        if (currentStatus == OrderStatus.CANCELLED) {
            throw new InvalidOrderException(
                    "Cancelled order status cannot be changed");
        }

        if (currentStatus == OrderStatus.DELIVERED) {
            throw new InvalidOrderException(
                    "Delivered order status cannot be changed");
        }

        if (currentStatus == status) {
            throw new InvalidOrderException(
                    "Order is already in " + status + " status");
        }

        /*
         * Cancellation has its own inventory/payment workflow.
         */
        if (status == OrderStatus.CANCELLED) {
            throw new InvalidOrderException(
                    "Order cancellation must use the cancellation workflow");
        }

        if (!isValidStatusTransition(
                currentStatus,
                status)) {

            throw new InvalidOrderException(
                    "Invalid order status transition: "
                            + currentStatus
                            + " -> "
                            + status);
        }

        /*
         * PENDING -> CONFIRMED requires successful payment.
         */
        if (currentStatus == OrderStatus.PENDING
                && status == OrderStatus.CONFIRMED) {

            var payment =
                    paymentRepository
                            .findByOrderId(order.getId())
                            .orElseThrow(() ->
                                    new InvalidOrderException(
                                            "Order cannot be confirmed without a payment"));

            if (payment.getStatus()
                    != PaymentStatus.SUCCESS) {

                throw new InvalidOrderException(
                        "Order cannot be confirmed until payment is successful");
            }
        }

        /*
         * CONFIRMED -> PROCESSING is an order-only transition.
         *
         * Shipping remains PENDING at this point.
         */
        if (currentStatus == OrderStatus.CONFIRMED
                && status == OrderStatus.PROCESSING) {

            LocalDateTime now = LocalDateTime.now();

            order.setStatus(OrderStatus.PROCESSING);
            order.setUpdatedAt(now);

            Order updatedOrder =
                    orderRepository.save(order);

            OrderStatusHistory history =
                    OrderStatusHistory.builder()
                            .order(updatedOrder)
                            .status(OrderStatus.PROCESSING)
                            .changedAt(now)
                            .remarks("Order status updated by admin")
                            .build();

            orderStatusHistoryRepository.save(history);

            return mapToResponse(updatedOrder);
        }

        /*
         * PROCESSING -> SHIPPED
         *
         * ShippingService synchronizes:
         * - Order -> SHIPPED
         * - Order items -> SHIPPED
         * - Shipping -> SHIPPED
         * - shippedAt
         * - OrderStatusHistory
         *
         * The shipping record must already exist because
         * shipping is created after payment confirmation.
         */
        if (currentStatus == OrderStatus.PROCESSING
                && status == OrderStatus.SHIPPED) {

            shippingRepository.findByOrderId(orderId)
                    .orElseThrow(() ->
                            new InvalidOrderException(
                                    "Shipping must be created before the order can be shipped"));

            shippingService.updateShippingStatus(
                    getShippingId(orderId),
                    "SHIPPED");

            Order updatedOrder =
                    orderRepository.findById(orderId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Order not found with id: "
                                                    + orderId));

            return mapToResponse(updatedOrder);
        }

        /*
         * SHIPPED -> OUT_FOR_DELIVERY
         *
         * ShippingService synchronizes:
         * - Shipping -> OUT_FOR_DELIVERY
         * - Order -> OUT_FOR_DELIVERY
         * - OrderStatusHistory
         */
        if (currentStatus == OrderStatus.SHIPPED
                && status == OrderStatus.OUT_FOR_DELIVERY) {

            shippingRepository.findByOrderId(orderId)
                    .orElseThrow(() ->
                            new InvalidOrderException(
                                    "Shipping record not found for this order"));

            shippingService.updateShippingStatus(
                    getShippingId(orderId),
                    "OUT_FOR_DELIVERY");

            Order updatedOrder =
                    orderRepository.findById(orderId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Order not found with id: "
                                                    + orderId));

            return mapToResponse(updatedOrder);
        }

        /*
         * OUT_FOR_DELIVERY -> DELIVERED
         *
         * ShippingService synchronizes:
         * - Shipping -> DELIVERED
         * - deliveredAt
         * - Order -> DELIVERED
         * - Order items -> DELIVERED
         * - OrderStatusHistory
         */
        if (currentStatus == OrderStatus.OUT_FOR_DELIVERY
                && status == OrderStatus.DELIVERED) {

            shippingRepository.findByOrderId(orderId)
                    .orElseThrow(() ->
                            new InvalidOrderException(
                                    "Shipping record not found for this order"));

            shippingService.updateShippingStatus(
                    getShippingId(orderId),
                    "DELIVERED");

            Order updatedOrder =
                    orderRepository.findById(orderId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Order not found with id: "
                                                    + orderId));

            return mapToResponse(updatedOrder);
        }

        /*
         * PENDING -> CONFIRMED
         *
         * This is intentionally handled here because it is
         * payment-dependent and does not change shipping status.
         */
        if (currentStatus == OrderStatus.PENDING
                && status == OrderStatus.CONFIRMED) {

            LocalDateTime now = LocalDateTime.now();

            order.setStatus(OrderStatus.CONFIRMED);
            order.setUpdatedAt(now);

            Order updatedOrder =
                    orderRepository.save(order);

            OrderStatusHistory history =
                    OrderStatusHistory.builder()
                            .order(updatedOrder)
                            .status(OrderStatus.CONFIRMED)
                            .changedAt(now)
                            .remarks("Order status updated by admin")
                            .build();

            orderStatusHistoryRepository.save(history);

            return mapToResponse(updatedOrder);
        }

        throw new InvalidOrderException(
                "Unsupported order status transition: "
                        + currentStatus
                        + " -> "
                        + status);
    }

    private Long getShippingId(Long orderId) {

        return shippingRepository
                .findByOrderId(orderId)
                .orElseThrow(() ->
                        new InvalidOrderException(
                                "Shipping record not found for order: "
                                        + orderId))
                .getId();
    }

    private boolean isValidStatusTransition(
            OrderStatus currentStatus,
            OrderStatus newStatus) {

        return switch (currentStatus) {

            case PENDING ->
                    newStatus == OrderStatus.CONFIRMED;

            case CONFIRMED ->
                    newStatus == OrderStatus.PROCESSING;

            case PROCESSING ->
                    newStatus == OrderStatus.SHIPPED;

            case SHIPPED ->
                    newStatus == OrderStatus.OUT_FOR_DELIVERY;

            case OUT_FOR_DELIVERY ->
                    newStatus == OrderStatus.DELIVERED;

            case DELIVERED,
                 CANCELLED ->
                    false;
        };
    }

    private void validateCouponForOrder(
            Coupon coupon,
            BigDecimal orderAmount) {

        if (coupon == null) {
            throw new InvalidOrderException(
                    "Coupon cannot be null");
        }

        if (orderAmount == null
                || orderAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw new InvalidOrderException(
                    "Invalid order amount");
        }

        LocalDateTime now = LocalDateTime.now();

        if (!Boolean.TRUE.equals(coupon.getActive())) {
            throw new InvalidOrderException(
                    "Coupon is inactive");
        }

        if (coupon.getStartDate() == null
                || coupon.getExpiryDate() == null) {

            throw new InvalidOrderException(
                    "Coupon validity dates are invalid");
        }

        if (now.isBefore(coupon.getStartDate())) {
            throw new InvalidOrderException(
                    "Coupon is not active yet");
        }

        if (now.isAfter(coupon.getExpiryDate())) {
            throw new InvalidOrderException(
                    "Coupon has expired");
        }

        if (coupon.getUsageLimit() != null
                && coupon.getUsedCount() != null
                && coupon.getUsedCount()
                >= coupon.getUsageLimit()) {

            throw new InvalidOrderException(
                    "Coupon usage limit has been reached");
        }

        if (coupon.getMinimumOrderAmount() != null
                && orderAmount.compareTo(
                        coupon.getMinimumOrderAmount()) < 0) {

            throw new InvalidOrderException(
                    "Minimum order amount is "
                            + coupon.getMinimumOrderAmount());
        }

        if (coupon.getDiscountType() == null
                || coupon.getDiscountValue() == null
                || coupon.getDiscountValue()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new InvalidOrderException(
                    "Coupon discount configuration is invalid");
        }

        if (coupon.getDiscountType()
                == DiscountType.PERCENTAGE
                && coupon.getDiscountValue()
                .compareTo(BigDecimal.valueOf(100)) > 0) {

            throw new InvalidOrderException(
                    "Percentage discount cannot exceed 100%");
        }
    }

    private BigDecimal calculateDiscount(
            Coupon coupon,
            BigDecimal orderAmount) {

        BigDecimal discount;

        if (coupon.getDiscountType()
                == DiscountType.PERCENTAGE) {

            discount =
                    orderAmount
                            .multiply(
                                    coupon.getDiscountValue())
                            .divide(
                                    BigDecimal.valueOf(100));
        } else {

            discount =
                    coupon.getDiscountValue();
        }

        if (coupon.getMaximumDiscountAmount() != null
                && discount.compareTo(
                        coupon.getMaximumDiscountAmount()) > 0) {

            discount =
                    coupon.getMaximumDiscountAmount();
        }

        if (discount.compareTo(orderAmount) > 0) {
            discount = orderAmount;
        }

        return discount;
    }

    private void validateOrderRequest(
            OrderRequest request) {

        if (request.getShippingAddress() == null
                || request.getShippingAddress().isBlank()) {

            throw new InvalidOrderException(
                    "Shipping address is required");
        }

        if (request.getShippingAddress().trim().length() > 1000) {

            throw new InvalidOrderException(
                    "Shipping address must not exceed 1000 characters");
        }

        if (request.getContactNumber() == null
                || request.getContactNumber().isBlank()) {

            throw new InvalidOrderException(
                    "Contact number is required");
        }

        if (request.getContactNumber().trim().length() > 20) {

            throw new InvalidOrderException(
                    "Contact number must not exceed 20 characters");
        }

        if (request.getCouponCode() != null
                && request.getCouponCode().trim().length() > 50) {

            throw new InvalidOrderException(
                    "Coupon code must not exceed 50 characters");
        }
    }

    private void validateOrderId(Long orderId) {

        if (orderId == null || orderId < 1) {
            throw new InvalidOrderException(
                    "Order id must be a positive number");
        }
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new UnauthorizedException(
                    "User is not authenticated");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }

    private String generateOrderNumber() {

        return "ORD-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }

    private OrderResponse mapToResponse(Order order) {

        List<OrderItemResponse> items =
                orderItemRepository
                        .findByOrderId(order.getId())
                        .stream()
                        .map(this::mapItemToResponse)
                        .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUser().getId())
                .status(order.getStatus().name())
                .totalAmount(order.getTotalAmount())
                .couponCode(
                        order.getCoupon() != null
                                ? order.getCoupon().getCode()
                                : null)
                .discountAmount(order.getDiscountAmount())
                .orderDate(order.getOrderDate())
                .updatedAt(order.getUpdatedAt())
                .shippingAddress(order.getShippingAddress())
                .contactNumber(order.getContactNumber())
                .items(items)
                .build();
    }

    private OrderItemResponse mapItemToResponse(
            OrderItem item) {

        ProductVariant variant =
                item.getProductVariant();

        return OrderItemResponse.builder()
                .id(item.getId())
                .productVariantId(variant.getId())
                .sku(variant.getSku())
                .variantName(variant.getVariantName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .status(item.getStatus().name())
                .build();
    }
}