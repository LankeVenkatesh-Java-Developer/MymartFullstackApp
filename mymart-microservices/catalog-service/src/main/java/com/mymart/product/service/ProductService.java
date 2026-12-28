package com.mymart.product.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.DuplicateResourceException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SlugUtil;
import com.mymart.product.client.dto.CategorySummary;
import com.mymart.product.internal.CategoryCatalogAdapter;
import com.mymart.product.config.CacheConfig;
import com.mymart.product.dto.ProductRequest;
import com.mymart.product.dto.ProductResponse;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.product.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryCatalogAdapter categoryClient;
    private final StorageService storageService;

    public PageResponse<ProductResponse> getProducts(String search, Long categoryId, String brand,
                                                     BigDecimal minPrice, BigDecimal maxPrice,
                                                     Boolean inStock, Integer minDiscount,
                                                     String sort, int page, int limit,
                                                     boolean includeInactive) {
        Pageable pageable = buildPageable(sort, page, limit);
        String status = includeInactive ? null : "ACTIVE";
        List<Long> categoryIds = resolveCategoryIds(categoryId);
        Page<Product> result = productRepository.search(
                status, categoryIds,
                (brand == null || brand.isBlank()) ? null : brand.trim(),
                minPrice, maxPrice, inStock, minDiscount,
                (search == null || search.isBlank()) ? null : search.trim(),
                pageable);
        Map<Long, String> categoryNames = resolveCategoryNames(result.getContent());
        return PageResponse.of(result, p -> toResponse(p, categoryNames));
    }

    public PageResponse<ProductResponse> getAdminProducts(String search, Long categoryId, String brand,
                                                          BigDecimal minPrice, BigDecimal maxPrice,
                                                          Boolean inStock, Integer minDiscount,
                                                          String status, String sort, int page, int limit) {
        Pageable pageable = buildPageable(sort, page, limit);
        String normalizedStatus = (status == null || status.isBlank()) ? null : status.trim().toUpperCase();
        List<Long> categoryIds = resolveCategoryIds(categoryId);
        Page<Product> result = productRepository.search(
                normalizedStatus, categoryIds,
                (brand == null || brand.isBlank()) ? null : brand.trim(),
                minPrice, maxPrice, inStock, minDiscount,
                (search == null || search.isBlank()) ? null : search.trim(),
                pageable);
        Map<Long, String> categoryNames = resolveCategoryNames(result.getContent());
        return PageResponse.of(result, p -> toResponse(p, categoryNames));
    }

    public ProductResponse getProductById(Long id) {
        Product product = findById(id);
        return toResponse(product, resolveCategoryNames(List.of(product)));
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'active::' + #id")
    public ProductResponse getActiveProductById(Long id) {
        Product product = findById(id);
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new ResourceNotFoundException("Product not found");
        }
        return toResponse(product, resolveCategoryNames(List.of(product)));
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'slug::' + #slug")
    public ProductResponse getProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new ResourceNotFoundException("Product not found");
        }
        return toResponse(product, resolveCategoryNames(List.of(product)));
    }

    public List<ProductResponse> getByCategory(Long categoryId, int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100));
        List<Long> categoryIds = resolveCategoryIds(categoryId);
        List<Product> products = categoryIds == null || categoryIds.isEmpty()
                ? List.of()
                : productRepository.search("ACTIVE", categoryIds, null, null, null, null, null,
                        null, pageable).getContent();
        Map<Long, String> categoryNames = resolveCategoryNames(products);
        return products.stream().map(p -> toResponse(p, categoryNames)).toList();
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'featured'")
    public List<ProductResponse> getFeatured() {
        return toResponseList(productRepository.findFeatured(PageRequest.of(0, 20)));
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'trending'")
    public List<ProductResponse> getTrending() {
        return toResponseList(productRepository.findTrending(PageRequest.of(0, 20)));
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'bestSellers'")
    public List<ProductResponse> getBestSellers() {
        return toResponseList(productRepository.findBestSellers(PageRequest.of(0, 20)));
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'latest'")
    public List<ProductResponse> getLatest() {
        return toResponseList(productRepository.findLatest(PageRequest.of(0, 20)));
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'offers'")
    public List<ProductResponse> getOffers() {
        return toResponseList(productRepository.findOffers(PageRequest.of(0, 20)));
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE, key = "'brands'")
    public List<String> getBrands() {
        return productRepository.findDistinctBrands();
    }

    @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        validateSkuAndSlug(request.getSku(), request.getName(), null);
        validateCategoryExists(request.getCategoryId());
        validatePricing(request.getPrice(), request.getOriginalPrice());
        List<String> images = normalizeImages(request.getImages(), request.getPrimaryImage());

        Product product = Product.builder()
                .name(request.getName().trim())
                .slug(uniqueSlug(request.getName()))
                .description(request.getDescription())
                .shortDescription(request.getShortDescription())
                .sku(request.getSku().trim().toUpperCase())
                .categoryId(request.getCategoryId())
                .brand(request.getBrand())
                .taxPercent(request.getTaxPercent())
                .weight(request.getWeight())
                .dimensions(request.getDimensions())
                .price(request.getPrice())
                .originalPrice(request.getOriginalPrice())
                .stockQuantity(request.getStockQuantity())
                .minStockLevel(request.getMinStockLevel() != null ? request.getMinStockLevel() : 0)
                .images(images)
                .primaryImage(primaryImage(images, request.getPrimaryImage()))
                .specifications(request.getSpecifications())
                .status(request.getStatus() != null ? request.getStatus() : "ACTIVE")
                .featured(Boolean.TRUE.equals(request.getFeatured()))
                .trending(Boolean.TRUE.equals(request.getTrending()))
                .bestSeller(Boolean.TRUE.equals(request.getBestSeller()))
                .latest(Boolean.TRUE.equals(request.getLatest()))
                .build();
        return toResponse(productRepository.save(product), resolveCategoryNames(List.of(product)));
    }

    @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findById(id);
        validateSkuAndSlug(request.getSku(), request.getName(), id);
        validateCategoryExists(request.getCategoryId());
        validatePricing(request.getPrice(), request.getOriginalPrice());

        product.setName(request.getName().trim());
        product.setSku(request.getSku().trim().toUpperCase());
        product.setCategoryId(request.getCategoryId());
        product.setBrand(request.getBrand());
        product.setTaxPercent(request.getTaxPercent());
        product.setWeight(request.getWeight());
        product.setDimensions(request.getDimensions());
        product.setPrice(request.getPrice());
        product.setOriginalPrice(request.getOriginalPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setMinStockLevel(request.getMinStockLevel() != null ? request.getMinStockLevel() : 0);
        if (request.getImages() != null) {
            List<String> images = normalizeImages(request.getImages(), request.getPrimaryImage());
            product.setImages(images);
            product.setPrimaryImage(primaryImage(images, request.getPrimaryImage()));
        } else if (request.getPrimaryImage() != null && !request.getPrimaryImage().isBlank()) {
            List<String> images = product.getImages() != null ? product.getImages() : List.of();
            if (!images.contains(request.getPrimaryImage().trim())) {
                throw new BadRequestException("Primary image must be one of the product images");
            }
            product.setPrimaryImage(request.getPrimaryImage().trim());
        }
        if (request.getSpecifications() != null) product.setSpecifications(request.getSpecifications());
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getShortDescription() != null) product.setShortDescription(request.getShortDescription());
        if (request.getStatus() != null) product.setStatus(request.getStatus());
        if (request.getFeatured() != null) product.setFeatured(request.getFeatured());
        if (request.getTrending() != null) product.setTrending(request.getTrending());
        if (request.getBestSeller() != null) product.setBestSeller(request.getBestSeller());
        if (request.getLatest() != null) product.setLatest(request.getLatest());
        return toResponse(productRepository.save(product), resolveCategoryNames(List.of(product)));
    }

    @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
    @Transactional
    public void deleteProduct(Long id) {
        Product product = findById(id);
        product.setStatus("INACTIVE");
        productRepository.save(product);
    }

    @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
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
        return toResponse(productRepository.save(product), resolveCategoryNames(List.of(product)));
    }

    @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
    @Transactional
    public String uploadImage(Long productId, MultipartFile file, boolean primary) throws Exception {
        Product product = findById(productId);
        String url = storageService.upload(file, "products/" + productId);
        List<String> images = product.getImages() != null
                ? new java.util.ArrayList<>(product.getImages())
                : new java.util.ArrayList<>();
        if (!images.contains(url)) {
            images.add(url);
        }
        product.setImages(images);
        if (primary || product.getPrimaryImage() == null || product.getPrimaryImage().isBlank()) {
            product.setPrimaryImage(url);
        }
        productRepository.save(product);
        return url;
    }

    @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
    @Transactional
    public ProductResponse removeImage(Long productId, String imageUrl) {
        Product product = findById(productId);
        List<String> images = product.getImages() != null
                ? new java.util.ArrayList<>(product.getImages())
                : new java.util.ArrayList<>();
        if (imageUrl == null || imageUrl.isBlank() || !images.remove(imageUrl)) {
            throw new ResourceNotFoundException("Product image not found");
        }
        product.setImages(images);
        if (imageUrl.equals(product.getPrimaryImage())) {
            product.setPrimaryImage(images.isEmpty() ? null : images.get(0));
        }
        return toResponse(productRepository.save(product), resolveCategoryNames(List.of(product)));
    }

    @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
    @Transactional
    public ProductResponse setPrimaryImage(Long productId, String imageUrl) {
        Product product = findById(productId);
        List<String> images = product.getImages() != null ? product.getImages() : List.of();
        if (imageUrl == null || imageUrl.isBlank() || !images.contains(imageUrl)) {
            throw new BadRequestException("Primary image must be one of the product images");
        }
        product.setPrimaryImage(imageUrl);
        return toResponse(productRepository.save(product), resolveCategoryNames(List.of(product)));
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private void validateCategoryExists(Long categoryId) {
        var response = categoryClient.getCategory(categoryId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ResourceNotFoundException("Category not found");
        }
        if (!"ACTIVE".equalsIgnoreCase(response.getData().getStatus())) {
            throw new BadRequestException("Cannot assign product to an inactive category");
        }
    }

    private void validatePricing(BigDecimal price, BigDecimal originalPrice) {
        if (originalPrice != null && price != null && price.compareTo(originalPrice) > 0) {
            throw new BadRequestException("Selling price cannot be greater than the original price");
        }
    }

    private List<Long> resolveCategoryIds(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        var response = categoryClient.getDescendantIds(categoryId);
        if (response == null || !response.isSuccess() || response.getData() == null || response.getData().isEmpty()) {
            return List.of(categoryId);
        }
        return response.getData();
    }

    private List<String> normalizeImages(List<String> images, String primaryImage) {
        List<String> normalized = images != null
                ? images.stream().filter(java.util.Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).distinct().toList()
                : List.of();
        if (primaryImage != null && !primaryImage.isBlank() && !normalized.contains(primaryImage.trim())) {
            List<String> withPrimary = new java.util.ArrayList<>();
            withPrimary.add(primaryImage.trim());
            withPrimary.addAll(normalized);
            return withPrimary;
        }
        return normalized;
    }

    private String primaryImage(List<String> images, String requestedPrimary) {
        if (requestedPrimary != null && !requestedPrimary.isBlank() && images.contains(requestedPrimary.trim())) {
            return requestedPrimary.trim();
        }
        return images.isEmpty() ? null : images.get(0);
    }

    private Map<Long, String> resolveCategoryNames(List<Product> products) {
        Set<Long> ids = products.stream()
                .map(Product::getCategoryId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        var response = categoryClient.getCategoriesByIds(List.copyOf(ids));
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (CategorySummary c : response.getData()) {
            names.put(c.getId(), c.getName());
        }
        return names;
    }

    private List<ProductResponse> toResponseList(List<Product> products) {
        Map<Long, String> categoryNames = resolveCategoryNames(products);
        return products.stream().map(p -> toResponse(p, categoryNames)).toList();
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
        return toResponse(p, resolveCategoryNames(List.of(p)));
    }

    public ProductResponse toResponse(Product p, Map<Long, String> categoryNames) {
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .slug(p.getSlug())
                .description(p.getDescription())
                .shortDescription(p.getShortDescription())
                .sku(p.getSku())
                .categoryId(p.getCategoryId())
                .category(p.getCategoryId() != null ? categoryNames.get(p.getCategoryId()) : null)
                .sellerId(p.getSellerId())
                .brand(p.getBrand())
                .taxPercent(p.getTaxPercent())
                .weight(p.getWeight())
                .dimensions(p.getDimensions())
                .price(p.getPrice())
                .originalPrice(p.getOriginalPrice())
                .discount(p.getDiscountPercent())
                .stockQuantity(p.getStockQuantity())
                .minStockLevel(p.getMinStockLevel())
                .images(p.getImages())
                .primaryImage(p.getPrimaryImage() != null ? p.getPrimaryImage() : (p.getImages() != null && !p.getImages().isEmpty() ? p.getImages().get(0) : null))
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
