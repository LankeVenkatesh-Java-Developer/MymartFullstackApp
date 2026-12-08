package com.mymart.review.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ForbiddenException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import com.mymart.review.client.ProductClient;
import com.mymart.review.client.UserClient;
import com.mymart.review.dto.ReviewRequest;
import com.mymart.review.entity.Review;
import com.mymart.review.repository.ReviewRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private ProductClient productClient;
    @Mock private UserClient userClient;

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(reviewRepository, productClient, userClient);
        authenticateAs(5L, "CUSTOMER");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(Long userId, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                String.valueOf(userId), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private ReviewRequest request(int rating) {
        ReviewRequest r = new ReviewRequest();
        r.setRating(rating);
        r.setTitle("Great");
        r.setComment("Loved it");
        return r;
    }

    @Test
    void createReview_rejectsDuplicate() {
        when(reviewRepository.existsByProductIdAndUserId(1L, 5L)).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> reviewService.createReview(1L, request(5)));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void createReview_rejectsMissingProduct() {
        when(reviewRepository.existsByProductIdAndUserId(1L, 5L)).thenReturn(false);
        when(productClient.getProduct(1L)).thenReturn(ApiResponse.error("not found"));

        assertThrows(ResourceNotFoundException.class,
                () -> reviewService.createReview(1L, request(5)));
    }

    @Test
    void createReview_savesAndRecalculatesRating() {
        when(reviewRepository.existsByProductIdAndUserId(1L, 5L)).thenReturn(false);
        when(productClient.getProduct(1L)).thenReturn(ApiResponse.success(Map.of("id", 1)));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });
        when(reviewRepository.averageRating(1L)).thenReturn(4.5);
        when(reviewRepository.countApproved(1L)).thenReturn(2L);
        when(userClient.getUsersByIds(anyList())).thenReturn(ApiResponse.success(List.of()));

        var response = reviewService.createReview(1L, request(5));

        assertEquals(10L, response.getId());
        assertEquals(5, response.getRating());
        verify(productClient).updateRating(eq(1L), argThat(m ->
                ((Number) m.get("average")).doubleValue() == 4.5
                        && ((Number) m.get("count")).longValue() == 2));
    }

    @Test
    void updateReview_forbiddenForOtherUser() {
        Review review = Review.builder().id(7L).productId(1L).userId(99L).rating(4).build();
        when(reviewRepository.findById(7L)).thenReturn(Optional.of(review));

        assertThrows(ForbiddenException.class,
                () -> reviewService.updateReview(7L, request(1)));
    }

    @Test
    void deleteReview_recalculatesRating() {
        Review review = Review.builder().id(7L).productId(1L).userId(5L).rating(4).build();
        when(reviewRepository.findById(7L)).thenReturn(Optional.of(review));
        when(reviewRepository.averageRating(1L)).thenReturn(0.0);
        when(reviewRepository.countApproved(1L)).thenReturn(0L);

        reviewService.deleteReview(7L);

        verify(reviewRepository).delete(review);
        verify(productClient).updateRating(eq(1L), anyMap());
    }

    @Test
    void deleteReview_notFound() {
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> reviewService.deleteReview(99L));
    }
}
