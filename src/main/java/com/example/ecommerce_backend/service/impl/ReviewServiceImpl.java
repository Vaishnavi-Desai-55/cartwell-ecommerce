package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.ReviewRequest;
import com.example.ecommerce_backend.dto.ReviewResponse;
import com.example.ecommerce_backend.entity.Product;
import com.example.ecommerce_backend.entity.Review;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.enums.OrderItemStatus;
import com.example.ecommerce_backend.enums.OrderStatus;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.OrderItemRepository;
import com.example.ecommerce_backend.repository.ProductRepository;
import com.example.ecommerce_backend.repository.ReviewRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public ReviewResponse createReview(@Valid ReviewRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Review request cannot be null");
        }

        validateProductId(request.getProductId());

        User user = getCurrentUser();

        Product product = productRepository
                .findById(request.getProductId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: "
                                        + request.getProductId()));

        /*
         * A user can have only one review for a product.
         */
        if (reviewRepository.existsByUserIdAndProductId(
                user.getId(),
                product.getId())) {

            throw new IllegalArgumentException(
                    "You have already reviewed this product");
        }

        /*
         * A customer can review a product only after
         * successfully purchasing it.
         */
        if (!hasPurchasedProduct(
                user.getId(),
                product.getId())) {

            throw new UnauthorizedException(
                    "You can review a product only after purchasing it");
        }

        Review review = Review.builder()
                .user(user)
                .product(product)
                .rating(request.getRating())
                .comment(request.getComment())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Review savedReview =
                reviewRepository.save(review);

        return mapToResponse(savedReview);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsByProduct(
            Long productId) {

        validateProductId(productId);

        Product product = productRepository
                .findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: "
                                        + productId));

        return reviewRepository
                .findByProductId(product.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewResponse getReviewById(Long id) {

        validateReviewId(id);

        Review review = reviewRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Review not found with id: " + id));

        return mapToResponse(review);
    }

    @Override
    @Transactional
    public ReviewResponse updateReview(
            Long id,
            @Valid ReviewRequest request) {

        validateReviewId(id);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Review request cannot be null");
        }

        validateProductId(request.getProductId());

        User user = getCurrentUser();

        Review review = reviewRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Review not found with id: " + id));

        /*
         * Only the review owner can update it.
         */
        if (review.getUser() == null
                || review.getUser().getId() == null
                || !review.getUser().getId().equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to update this review");
        }

        /*
         * Product cannot be changed while updating a review.
         */
        if (review.getProduct() == null
                || review.getProduct().getId() == null
                || !review.getProduct().getId()
                        .equals(request.getProductId())) {

            throw new IllegalArgumentException(
                    "Product cannot be changed while updating a review");
        }

        review.setRating(request.getRating());
        review.setComment(request.getComment());
        review.setUpdatedAt(LocalDateTime.now());

        Review updatedReview =
                reviewRepository.save(review);

        return mapToResponse(updatedReview);
    }

    @Override
    @Transactional
    public void deleteReview(Long id) {

        validateReviewId(id);

        User user = getCurrentUser();

        Review review = reviewRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Review not found with id: " + id));

        /*
         * Only the review owner can delete it.
         */
        if (review.getUser() == null
                || review.getUser().getId() == null
                || !review.getUser().getId().equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not authorized to delete this review");
        }

        reviewRepository.delete(review);
    }

    private boolean hasPurchasedProduct(
            Long userId,
            Long productId) {

        return orderItemRepository.existsPurchasedProduct(
                userId,
                productId,
                OrderStatus.CONFIRMED,
                OrderItemStatus.CONFIRMED);
    }

    private void validateProductId(Long productId) {

        if (productId == null || productId < 1) {
            throw new IllegalArgumentException(
                    "Product id must be a positive number");
        }
    }

    private void validateReviewId(Long reviewId) {

        if (reviewId == null || reviewId < 1) {
            throw new IllegalArgumentException(
                    "Review id must be a positive number");
        }
    }

    private ReviewResponse mapToResponse(
            Review review) {

        return ReviewResponse.builder()
                .id(review.getId())
                .userId(review.getUser().getId())
                .userName(review.getUser().getName())
                .productId(review.getProduct().getId())
                .productName(review.getProduct().getName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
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

        String email = authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }
}