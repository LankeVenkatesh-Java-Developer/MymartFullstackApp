package com.mymart.review.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ForbiddenException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.review.dto.ReviewRequest;
import com.mymart.review.dto.ReviewResponse;
import com.mymart.review.entity.Review;
import com.mymart.review.repository.ReviewRepository;
import com.mymart.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;

    public PageResponse<ReviewResponse> getProductReviews(Long productId, int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Review> result = reviewRepository.findByProduct_IdAndStatusOrderByCreatedAtDesc(
                productId, Review.ReviewStatus.APPROVED, pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public Optional<ReviewResponse> getMyReview(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return reviewRepository.findByProduct_IdAndUser_Id(productId, userId)
                .map(this::toResponse);
    }

    @Transactional
    public ReviewResponse createReview(Long productId, ReviewRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (reviewRepository.existsByProduct_IdAndUser_Id(productId, userId)) {
            throw new BadRequestException("You have already reviewed this product");
        }
        User user = SecurityUtils.getCurrentUser();
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        Review review = Review.builder()
                .product(product)
                .user(user)
                .rating(request.getRating())
                .title(request.getTitle())
                .comment(request.getComment())
                .status(Review.ReviewStatus.APPROVED)
                .build();
        review = reviewRepository.save(review);
        recalculateProductRating(product);
        return toResponse(review);
    }

    @Transactional
    public ReviewResponse updateReview(Long reviewId, ReviewRequest request) {
        Review review = findReview(reviewId);
        Long userId = SecurityUtils.getCurrentUserId();
        if (!review.getUser().getId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You can only edit your own review");
        }
        review.setRating(request.getRating());
        review.setTitle(request.getTitle());
        review.setComment(request.getComment());
        review = reviewRepository.save(review);
        recalculateProductRating(review.getProduct());
        return toResponse(review);
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        Review review = findReview(reviewId);
        Long userId = SecurityUtils.getCurrentUserId();
        if (!review.getUser().getId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You can only delete your own review");
        }
        Product product = review.getProduct();
        reviewRepository.delete(review);
        recalculateProductRating(product);
    }

    private void recalculateProductRating(Product product) {
        double avg = reviewRepository.averageRating(product.getId());
        long count = reviewRepository.countApproved(product.getId());
        product.setRating(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
        product.setReviewCount((int) count);
        productRepository.save(product);
    }

    private Review findReview(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    private ReviewResponse toResponse(Review r) {
        return ReviewResponse.builder()
                .id(r.getId())
                .productId(r.getProduct().getId())
                .userId(r.getUser().getId())
                .userName(r.getUser().getFullName())
                .rating(r.getRating())
                .title(r.getTitle())
                .comment(r.getComment())
                .status(r.getStatus().name())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
