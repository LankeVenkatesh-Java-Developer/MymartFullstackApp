package com.mymart.product.service;

import com.mymart.category.entity.Category;
import com.mymart.category.repository.CategoryRepository;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.DuplicateResourceException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SlugUtil;
import com.mymart.product.dto.ProductRequest;
import com.mymart.product.dto.ProductResponse;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StorageService storageService;

    public PageResponse<ProductResponse> getProducts(String search, Long categoryId, String brand,
                                                     BigDecimal minPrice, BigDecimal maxPrice,
                                                     Boolean inStock, Integer minDiscount,
                                                     String sort, int page, int limit,
                                                     boolean includeInactive) {
        Pageable pageable = buildPageable(sort, page, limit);
        String status = includeInactive ? null : "ACTIVE";
        Page<Product> result = productRepository.search(
                status, categoryId,
                (brand == null || brand.isBlank()) ? null : brand.trim(),
                minPrice, maxPrice, inStock, minDiscount,
                (search == null || search.isBlank()) ? null : search.trim(),
                pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public ProductResponse getProductById(Long id) {
        return toResponse(findById(id));
    }

    public ProductResponse getProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new ResourceNotFoundException("Product not found");
        }
        return toResponse(product);
    }

    public List<ProductResponse> getByCategory(Long categoryId, int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100));
        return productRepository.findByCategory(categoryId, pageable).getContent()
                .stream().map(this::toResponse).toList();
    }

    public List<ProductResponse> getFeatured() {
        return productRepository.findFeatured(PageRequest.of(0, 20)).stream()
                .map(this::toResponse).toList();
    }

    public List<ProductResponse> getTrending() {
        return productRepository.findTrending(PageRequest.of(0, 20)).stream()
                .map(this::toResponse).toList();
    }

    public List<ProductResponse> getBestSellers() {
        return productRepository.findBestSellers(PageRequest.of(0, 20)).stream()
                .map(this::toResponse).toList();
    }

    public List<ProductResponse> getLatest() {
        return productRepository.findLatest(PageRequest.of(0, 20)).stream()
                .map(this::toResponse).toList();
    }

    public List<ProductResponse> getOffers() {
        return productRepository.findOffers(PageRequest.of(0, 20)).stream()
                .map(this::toResponse).toList();
    }

    public List<String> getBrands() {
        return productRepository.findDistinctBrands();
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        validateSkuAndSlug(request.getSku(), request.getName(), null);
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Product product = Product.builder()
                .name(request.getName().trim())
                .slug(uniqueSlug(request.getName()))
                .description(request.getDescription())
                .sku(request.getSku().trim().toUpperCase())
                .category(category)
                .brand(request.getBrand())
                .price(request.getPrice())
                .originalPrice(request.getOriginalPrice())
                .stockQuantity(request.getStockQuantity())
                .images(request.getImages())
                .specifications(request.getSpecifications())
                .status(request.getStatus() != null ? request.getStatus() : "ACTIVE")
                .featured(Boolean.TRUE.equals(request.getFeatured()))
                .trending(Boolean.TRUE.equals(request.getTrending()))
                .bestSeller(Boolean.TRUE.equals(request.getBestSeller()))
                .latest(Boolean.TRUE.equals(request.getLatest()))
                .build();
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findById(id);
        validateSkuAndSlug(request.getSku(), request.getName(), id);
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        product.setName(request.getName().trim());
        product.setSku(request.getSku().trim().toUpperCase());
        product.setCategory(category);
        product.setBrand(request.getBrand());
        product.setPrice(request.getPrice());
        product.setOriginalPrice(request.getOriginalPrice());
        product.setStockQuantity(request.getStockQuantity());
        if (request.getImages() != null) product.setImages(request.getImages());
        if (request.getSpecifications() != null) product.setSpecifications(request.getSpecifications());
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getStatus() != null) product.setStatus(request.getStatus());
        if (request.getFeatured() != null) product.setFeatured(request.getFeatured());
        if (request.getTrending() != null) product.setTrending(request.getTrending());
        if (request.getBestSeller() != null) product.setBestSeller(request.getBestSeller());
        if (request.getLatest() != null) product.setLatest(request.getLatest());
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = findById(id);
        product.setStatus("INACTIVE");
        productRepository.save(product);
    }

    @Transactional
    public ProductResponse updateProductStatus(Long id, String status) {
        if (status == null || status.isBlank()) {
            throw new BadRequestException("Status is required");
        }
        String normalized = status.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized)) {
            throw new BadRequestException("Status must be ACTIVE or INACTIVE");
        }
        Product product = findById(id);
        product.setStatus(normalized);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public String uploadImage(Long productId, MultipartFile file) throws Exception {
        Product product = findById(productId);
        String url = storageService.upload(file, "products/" + productId);
        List<String> images = product.getImages() != null ? new java.util.ArrayList<>(product.getImages()) : new java.util.ArrayList<>();
        images.add(url);
        product.setImages(images);
        productRepository.save(product);
        return url;
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private void validateSkuAndSlug(String sku, String name, Long excludeId) {
        productRepository.findBySku(sku.trim().toUpperCase()).ifPresent(existing -> {
            if (excludeId == null || !existing.getId().equals(excludeId)) {
                throw new DuplicateResourceException("SKU already exists: " + sku);
            }
        });
    }

    private String uniqueSlug(String name) {
        String base = SlugUtil.toSlug(name);
        String slug = base;
        int i = 1;
        while (productRepository.existsBySlug(slug)) {
            slug = base + "-" + (++i);
        }
        return slug;
    }

    private Pageable buildPageable(String sort, int page, int limit) {
        int safePage = Math.max(page - 1, 0);
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        Sort sorting = switch (sort == null ? "newest" : sort) {
            case "price_low_high" -> Sort.by("price").ascending();
            case "price_high_low" -> Sort.by("price").descending();
            case "popularity", "rating" -> Sort.by("reviewCount").descending().and(Sort.by("rating").descending());
            case "name" -> Sort.by("name").ascending();
            default -> Sort.by("createdAt").descending();
        };
        return PageRequest.of(safePage, safeLimit, sorting);
    }

    public ProductResponse toResponse(Product p) {
        Category cat = p.getCategory();
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .slug(p.getSlug())
                .description(p.getDescription())
                .sku(p.getSku())
                .categoryId(cat != null ? cat.getId() : null)
                .category(cat != null ? cat.getName() : null)
                .brand(p.getBrand())
                .price(p.getPrice())
                .originalPrice(p.getOriginalPrice())
                .discount(p.getDiscountPercent())
                .stockQuantity(p.getStockQuantity())
                .images(p.getImages())
                .specifications(p.getSpecifications())
                .rating(p.getRating())
                .reviewCount(p.getReviewCount())
                .status(p.getStatus())
                .featured(p.isFeatured())
                .trending(p.isTrending())
                .bestSeller(p.isBestSeller())
                .latest(p.isLatest())
                .inStock(p.isInStock())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
