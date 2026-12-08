package com.mymart.cart.service;

import com.mymart.cart.CartConstants;
import com.mymart.cart.client.ProductClient;
import com.mymart.cart.client.dto.ProductSummary;
import com.mymart.cart.dto.*;
import com.mymart.cart.entity.CartItem;
import com.mymart.cart.entity.Coupon;
import com.mymart.cart.repository.CartItemRepository;
import com.mymart.cart.repository.CouponRepository;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final CouponRepository couponRepository;
    private final ProductClient productClient;

    public CartResponse getCart() {
        return getCartForUser(SecurityUtils.getCurrentUserId());
    }

    public CartResponse getCartForUser(Long userId) {
        List<CartItem> items = cartItemRepository.findByUserId(userId);
        String couponCode = items.stream().map(CartItem::getCouponCode)
                .filter(c -> c != null && !c.isBlank()).findFirst().orElse(null);
        return buildCartResponse(items, couponCode);
    }

    @Transactional
    public CartResponse addItem(CartItemRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        ProductSummary product = getProduct(request.getProductId());
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new BadRequestException("Product is not available");
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, product.getId())
                .orElse(null);
        int newQty = (item != null ? item.getQuantity() : 0) + request.getQuantity();
        if (newQty > product.getStockQuantity()) {
            throw new BadRequestException("Requested quantity exceeds available stock (" + product.getStockQuantity() + ")");
        }
        if (item == null) {
            item = CartItem.builder().userId(userId).productId(product.getId()).quantity(request.getQuantity()).build();
        } else {
            item.setQuantity(newQty);
        }
        cartItemRepository.save(item);
        return getCart();
    }

    @Transactional
    public CartResponse updateItem(Long itemId, CartItemUpdateRequest request) {
        CartItem item = cartItemRepository.findByIdAndUserId(itemId, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        ProductSummary product = getProduct(item.getProductId());
        if (request.getQuantity() > product.getStockQuantity()) {
            throw new BadRequestException("Requested quantity exceeds available stock");
        }
        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);
        return getCart();
    }

    @Transactional
    public CartResponse removeItem(Long itemId) {
        CartItem item = cartItemRepository.findByIdAndUserId(itemId, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        cartItemRepository.delete(item);
        return getCart();
    }

    @Transactional
    public void clearCart() {
        cartItemRepository.deleteByUserId(SecurityUtils.getCurrentUserId());
    }

    @Transactional
    public CartResponse applyCoupon(CouponRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        List<CartItem> items = cartItemRepository.findByUserId(userId);
        if (items.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCase(request.getCouponCode().trim())
                .orElseThrow(() -> new BadRequestException("Invalid coupon code"));
        if (!coupon.isCurrentlyValid()) {
            throw new BadRequestException("Coupon is not valid or has expired");
        }
        CartResponse cart = buildCartResponse(items, null);
        if (cart.getSubtotal().compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new BadRequestException("Order subtotal is below the minimum required for this coupon");
        }
        for (CartItem item : items) {
            item.setCouponCode(coupon.getCode().toUpperCase());
        }
        cartItemRepository.saveAll(items);
        return buildCartResponse(items, coupon.getCode().toUpperCase());
    }

    @Transactional
    public CartResponse removeCoupon() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<CartItem> items = cartItemRepository.findByUserId(userId);
        items.forEach(i -> i.setCouponCode(null));
        cartItemRepository.saveAll(items);
        return buildCartResponse(items, null);
    }

    public Coupon validateCouponForOrder(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) return null;
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BadRequestException("Invalid coupon code"));
        if (!coupon.isCurrentlyValid()) {
            throw new BadRequestException("Coupon is not valid or has expired");
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new BadRequestException("Order subtotal is below the minimum required for this coupon");
        }
        return coupon;
    }

    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal) {
        if (coupon == null) return BigDecimal.ZERO;
        BigDecimal discount;
        if ("PERCENTAGE".equalsIgnoreCase(coupon.getDiscountType())) {
            discount = subtotal.multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue();
        }
        if (coupon.getMaxDiscount() != null && discount.compareTo(coupon.getMaxDiscount()) > 0) {
            discount = coupon.getMaxDiscount();
        }
        return discount.min(subtotal);
    }

    @Transactional
    public void incrementCouponUsage(String code) {
        if (code == null || code.isBlank()) return;
        couponRepository.findByCodeIgnoreCase(code.trim()).ifPresent(c -> {
            c.setUsedCount(c.getUsedCount() + 1);
            couponRepository.save(c);
        });
    }

    @Transactional
    public void clearCartForUser(Long userId) {
        cartItemRepository.deleteByUserId(userId);
    }

    private ProductSummary getProduct(Long productId) {
        var response = productClient.getProduct(productId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ResourceNotFoundException("Product not found");
        }
        return response.getData();
    }

    private Map<Long, ProductSummary> getProducts(List<CartItem> items) {
        List<Long> ids = items.stream().map(CartItem::getProductId).distinct().toList();
        if (ids.isEmpty()) return Map.of();
        var response = productClient.getProductsByIds(ids);
        Map<Long, ProductSummary> map = new HashMap<>();
        if (response != null && response.isSuccess() && response.getData() != null) {
            for (ProductSummary p : response.getData()) {
                map.put(p.getId(), p);
            }
        }
        return map;
    }

    private CartResponse buildCartResponse(List<CartItem> items, String couponCode) {
        Map<Long, ProductSummary> products = getProducts(items);
        List<CartItemResponse> itemResponses = items.stream()
                .filter(i -> products.containsKey(i.getProductId()))
                .map(item -> {
                    ProductSummary p = products.get(item.getProductId());
                    BigDecimal lineTotal = p.getPrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    return CartItemResponse.builder()
                            .id(item.getId())
                            .productId(item.getProductId())
                            .product(ProductResponse.fromSummary(p))
                            .quantity(item.getQuantity())
                            .price(p.getPrice())
                            .total(lineTotal)
                            .build();
                }).toList();

        BigDecimal subtotal = itemResponses.stream()
                .map(CartItemResponse::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Coupon coupon = couponCode != null
                ? couponRepository.findByCodeIgnoreCase(couponCode).orElse(null) : null;
        BigDecimal discount = calculateDiscount(coupon, subtotal);
        BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(CartConstants.FREE_SHIPPING_THRESHOLD)) >= 0
                || subtotal.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO : BigDecimal.valueOf(CartConstants.SHIPPING_FEE);
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal tax = taxable.multiply(BigDecimal.valueOf(CartConstants.TAX_RATE))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(shipping).add(tax).setScale(2, RoundingMode.HALF_UP);

        return CartResponse.builder()
                .items(itemResponses)
                .subtotal(subtotal)
                .discount(discount)
                .shipping(shipping)
                .tax(tax)
                .total(total)
                .couponCode(coupon != null ? coupon.getCode() : null)
                .build();
    }
}
