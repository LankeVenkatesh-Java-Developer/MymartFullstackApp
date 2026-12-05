package com.mymart.cart.service;

import com.mymart.cart.dto.*;
import com.mymart.cart.entity.CartItem;
import com.mymart.cart.entity.Coupon;
import com.mymart.cart.repository.CartItemRepository;
import com.mymart.cart.repository.CouponRepository;
import com.mymart.common.constants.AppConstants;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.product.dto.ProductResponse;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.product.service.ProductService;
import com.mymart.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final CouponRepository couponRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public CartResponse getCart() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<CartItem> items = cartItemRepository.findByUser_Id(userId);
        String couponCode = items.stream().map(CartItem::getCouponCode)
                .filter(c -> c != null && !c.isBlank()).findFirst().orElse(null);
        return buildCartResponse(items, couponCode);
    }

    @Transactional
    public CartResponse addItem(CartItemRequest request) {
        User user = SecurityUtils.getCurrentUser();
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new BadRequestException("Product is not available");
        }

        CartItem item = cartItemRepository.findByUser_IdAndProduct_Id(user.getId(), product.getId())
                .orElse(null);
        int newQty = (item != null ? item.getQuantity() : 0) + request.getQuantity();
        if (newQty > product.getStockQuantity()) {
            throw new BadRequestException("Requested quantity exceeds available stock (" + product.getStockQuantity() + ")");
        }
        if (item == null) {
            item = CartItem.builder().user(user).product(product).quantity(request.getQuantity()).build();
        } else {
            item.setQuantity(newQty);
        }
        cartItemRepository.save(item);
        return getCart();
    }

    @Transactional
    public CartResponse updateItem(Long itemId, CartItemUpdateRequest request) {
        CartItem item = cartItemRepository.findByIdAndUser_Id(itemId, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        if (request.getQuantity() > item.getProduct().getStockQuantity()) {
            throw new BadRequestException("Requested quantity exceeds available stock");
        }
        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);
        return getCart();
    }

    @Transactional
    public CartResponse removeItem(Long itemId) {
        CartItem item = cartItemRepository.findByIdAndUser_Id(itemId, SecurityUtils.getCurrentUserId())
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
        List<CartItem> items = cartItemRepository.findByUser_Id(userId);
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
        List<CartItem> items = cartItemRepository.findByUser_Id(userId);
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

    private CartResponse buildCartResponse(List<CartItem> items, String couponCode) {
        List<CartItemResponse> itemResponses = items.stream().map(item -> {
            ProductResponse product = productService.toResponse(item.getProduct());
            BigDecimal lineTotal = item.getProduct().getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            return CartItemResponse.builder()
                    .id(item.getId())
                    .productId(item.getProduct().getId())
                    .product(product)
                    .quantity(item.getQuantity())
                    .price(item.getProduct().getPrice())
                    .total(lineTotal)
                    .build();
        }).toList();

        BigDecimal subtotal = items.stream()
                .map(i -> i.getProduct().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Coupon coupon = couponCode != null
                ? couponRepository.findByCodeIgnoreCase(couponCode).orElse(null) : null;
        BigDecimal discount = calculateDiscount(coupon, subtotal);
        BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(AppConstants.FREE_SHIPPING_THRESHOLD)) >= 0
                || subtotal.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO : BigDecimal.valueOf(AppConstants.SHIPPING_FEE);
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal tax = taxable.multiply(BigDecimal.valueOf(AppConstants.TAX_RATE))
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
