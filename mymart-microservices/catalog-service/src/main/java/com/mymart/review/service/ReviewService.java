package com.mymart.review.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ForbiddenException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.review.client.UserClient;
import com.mymart.review.internal.ProductRatingAdapter;
import com.mymart.review.dto.ReviewRequest;
import com.mymart.review.dto.ReviewResponse;
import com.mymart.review.entity.Review;
import com.mymart.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRatingAdapter productClient;
    private final UserClient userClient;

    public PageResponse<ReviewResponse> getProductReviews(Long productId, int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Review> result = reviewRepository.findByProductIdAndStatusOrderByCreatedAtDesc(
                productId, Review.ReviewStatus.APPROVED, pageable);
        Map<Long, String> userNames = resolveUserNames(result.getContent());
        return PageResponse.of(result, r -> toResponse(r, userNames));
    }

    public Optional<ReviewResponse> getMyReview(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return reviewRepository.findByProductIdAndUserId(productId, userId)
                .map(r -> toResponse(r, resolveUserNames(List.of(r))));
    }

    @Transactional
    public ReviewResponse createReview(Long productId, ReviewRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (reviewRepository.existsByProductIdAndUserId(productId, userId)) {
            throw new BadRequestException("You have already reviewed this product");
        }
        verifyProductExists(productId);

        Review review = Review.builder()
                .productId(productId)
                .userId(userId)
                .rating(request.getRating())
                .title(request.getTitle())
                .comment(request.getComment())
                .status(Review.ReviewStatus.APPROVED)
                .build();
        review = reviewRepository.save(review);
        recalculateProductRating(productId);
        return toResponse(review, resolveUserNames(List.of(review)));
    }

    @Transactional
    public ReviewResponse updateReview(Long reviewId, ReviewRequest request) {
        Review review = findReview(reviewId);
        Long userId = SecurityUtils.getCurrentUserId();
        if (!review.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You can only edit your own review");
        }
        review.setRating(request.getRating());
        review.setTitle(request.getTitle());
        review.setComment(request.getComment());
        review = reviewRepository.save(review);
        recalculateProductRating(review.getProductId());
        return toResponse(review, resolveUserNames(List.of(review)));
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        Review review = findReview(reviewId);
        Long userId = SecurityUtils.getCurrentUserId();
        if (!review.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You can only delete your own review");
        }
        Long productId = review.getProductId();
        reviewRepository.delete(review);
        recalculateProductRating(productId);
    }

    private void verifyProductExists(Long productId) {
        var response = productClient.getProduct(productId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ResourceNotFoundException("Product not found");
        }
    }

    /**
     * Recomputes the approved-review average/count and pushes the aggregate to
     * product-service (which owns the products table).
     */
    private void recalculateProductRating(Long productId) {
        double avg = reviewRepository.averageRating(productId);
        long count = reviewRepository.countApproved(productId);
        try {
            productClient.updateRating(productId, Map.of("average", avg, "count", count));
        } catch (Exception e) {
            log.warn("Failed to update rating aggregate for product {}: {}", productId, e.getMessage());
        }
    }

    private Review findReview(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    /** Batch-resolves reviewer display names via user-service. */
    private Map<Long, String> resolveUserNames(List<Review> reviews) {
        List<Long> userIds = reviews.stream().map(Review::getUserId).distinct().toList();
        if (userIds.isEmpty()) return Map.of();
        try {
            var response = userClient.getUsersByIds(userIds);
            if (response != null && response.isSuccess() && response.getData() != null) {
                return response.getData().stream()
                        .filter(u -> u.get("id") instanceof Number)
                        .collect(Collectors.toMap(
                                u -> ((Number) u.get("id")).longValue(),
                                u -> {
                                    Object fullName = u.get("fullName");
                                    if (fullName == null) {
                                        fullName = (u.get("firstName") != null ? u.get("firstName") : "")
                                                + " " + (u.get("lastName") != null ? u.get("lastName") : "");
                                    }
                                    return fullName.toString().trim();
                                },
                                (a, b) -> a));
            }
        } catch (Exception e) {
            log.warn("Failed to resolve reviewer names: {}", e.getMessage());
        }
        return Map.of();
    }

    private ReviewResponse toResponse(Review r, Map<Long, String> userNames) {
        return ReviewResponse.builder()
                .id(r.getId())
                .productId(r.getProductId())
                .userId(r.getUserId())
                .userName(userNames.getOrDefault(r.getUserId(), "Customer"))
                .rating(r.getRating())
                .title(r.getTitle())
                .comment(r.getComment())
                .status(r.getStatus().name())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
