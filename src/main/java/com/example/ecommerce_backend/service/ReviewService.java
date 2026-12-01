package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.ReviewRequest;
import com.example.ecommerce_backend.dto.ReviewResponse;

import java.util.List;

public interface ReviewService {

    ReviewResponse createReview(ReviewRequest request);

    List<ReviewResponse> getReviewsByProduct(Long productId);

    ReviewResponse getReviewById(Long id);

    ReviewResponse updateReview(Long id, ReviewRequest request);

    void deleteReview(Long id);
}