package com.mymart.cart.service;

import com.mymart.cart.dto.CouponResponse;
import com.mymart.cart.dto.CouponUpsertRequest;
import com.mymart.cart.entity.Coupon;
import com.mymart.cart.repository.CouponRepository;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin coupon management (CRUD). Customer-facing validation stays in CartService.
 */
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;

    @Transactional(readOnly = true)
    public List<CouponResponse> getAllCoupons() {
        return couponRepository.findAll().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CouponResponse getCoupon(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public CouponResponse createCoupon(CouponUpsertRequest request) {
        String code = request.getCode().trim().toUpperCase();
        couponRepository.findByCodeIgnoreCase(code).ifPresent(c -> {
            throw new BadRequestException("Coupon code already exists: " + code);
        });
        validate(request);
        Coupon coupon = Coupon.builder()
                .code(code)
                .description(request.getDescription())
                .discountType(request.getDiscountType().toUpperCase())
                .discountValue(request.getDiscountValue())
                .minOrderAmount(request.getMinOrderAmount() != null ? request.getMinOrderAmount() : java.math.BigDecimal.ZERO)
                .maxDiscount(request.getMaxDiscount())
                .usageLimit(request.getUsageLimit())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .active(request.getActive() == null || request.getActive())
                .build();
        return toResponse(couponRepository.save(coupon));
    }

    @Transactional
    public CouponResponse updateCoupon(Long id, CouponUpsertRequest request) {
        Coupon coupon = findById(id);
        validate(request);
        String code = request.getCode().trim().toUpperCase();
        couponRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BadRequestException("Coupon code already exists: " + code);
            }
        });
        coupon.setCode(code);
        coupon.setDescription(request.getDescription());
        coupon.setDiscountType(request.getDiscountType().toUpperCase());
        coupon.setDiscountValue(request.getDiscountValue());
        coupon.setMinOrderAmount(request.getMinOrderAmount() != null ? request.getMinOrderAmount() : java.math.BigDecimal.ZERO);
        coupon.setMaxDiscount(request.getMaxDiscount());
        coupon.setUsageLimit(request.getUsageLimit());
        coupon.setStartDate(request.getStartDate());
        coupon.setEndDate(request.getEndDate());
        if (request.getActive() != null) coupon.setActive(request.getActive());
        return toResponse(couponRepository.save(coupon));
    }

    @Transactional
    public CouponResponse toggleCoupon(Long id) {
        Coupon coupon = findById(id);
        coupon.setActive(!coupon.isActive());
        return toResponse(couponRepository.save(coupon));
    }

    @Transactional
    public void deleteCoupon(Long id) {
        Coupon coupon = findById(id);
        if (coupon.getUsedCount() > 0) {
            throw new BadRequestException("Cannot delete coupon: it has been used " + coupon.getUsedCount() + " time(s). Deactivate it instead.");
        }
        couponRepository.delete(coupon);
    }

    private void validate(CouponUpsertRequest request) {
        if ("PERCENTAGE".equalsIgnoreCase(request.getDiscountType())
                && request.getDiscountValue().compareTo(new java.math.BigDecimal("100")) > 0) {
            throw new BadRequestException("Percentage discount cannot exceed 100");
        }
        if (request.getStartDate() != null && request.getEndDate() != null
                && request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("End date must be after start date");
        }
        if (request.getUsageLimit() != null && request.getUsageLimit() < 1) {
            throw new BadRequestException("Usage limit must be at least 1");
        }
    }

    private Coupon findById(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
    }

    private CouponResponse toResponse(Coupon c) {
        return CouponResponse.builder()
                .id(c.getId())
                .code(c.getCode())
                .description(c.getDescription())
                .discountType(c.getDiscountType())
                .discountValue(c.getDiscountValue())
                .minOrderAmount(c.getMinOrderAmount())
                .maxDiscount(c.getMaxDiscount())
                .usageLimit(c.getUsageLimit())
                .usedCount(c.getUsedCount())
                .startDate(c.getStartDate())
                .endDate(c.getEndDate())
                .active(c.isActive())
                .currentlyValid(c.isCurrentlyValid())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
