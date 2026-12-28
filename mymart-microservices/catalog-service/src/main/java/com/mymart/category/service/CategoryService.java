package com.mymart.category.service;

import com.mymart.category.internal.ProductCatalogAdapter;
import com.mymart.category.dto.CategoryRequest;
import com.mymart.category.dto.CategoryResponse;
import com.mymart.category.dto.CategorySummary;
import com.mymart.category.entity.Category;
import com.mymart.category.config.CacheConfig;
import com.mymart.category.repository.CategoryRepository;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SlugUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductCatalogAdapter productClient;

    public PageResponse<CategoryResponse> getCategories(String search, String status, int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100));
        Page<Category> result = categoryRepository.searchRootCategories(
                (search == null || search.isBlank()) ? null : search.trim(),
                (status == null || status.isBlank()) ? null : status.toUpperCase(),
                pageable);
        Map<Long, Long> counts = productCounts();
        return PageResponse.of(result, c -> toResponse(c, null, counts));
    }

    public PageResponse<CategoryResponse> getAllCategories(String search, String status, int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100));
        Page<Category> result = categoryRepository.searchCategories(
                (search == null || search.isBlank()) ? null : search.trim(),
                (status == null || status.isBlank()) ? null : status.toUpperCase(),
                pageable);
        Map<Long, Long> counts = productCounts();
        return PageResponse.of(result, c -> toResponse(c, null, counts));
    }

    @Cacheable(cacheNames = CacheConfig.CATEGORIES_CACHE, key = "'options'")
    public List<CategorySummary> getCategoryOptions() {
        return categoryRepository.findAll().stream()
                .sorted((a, b) -> {
                    int order = Integer.compare(a.getSortOrder(), b.getSortOrder());
                    return order != 0 ? order : a.getName().compareToIgnoreCase(b.getName());
                })
                .map(c -> CategorySummary.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .slug(c.getSlug())
                        .status(c.getStatus())
                        .parentId(c.getParent() != null ? c.getParent().getId() : null)
                        .build())
                .toList();
    }

    @Cacheable(cacheNames = CacheConfig.CATEGORIES_CACHE, key = "'id::' + #id")
    public CategoryResponse getCategoryById(Long id) {
        return toResponse(findById(id));
    }

    @Cacheable(cacheNames = CacheConfig.CATEGORIES_CACHE, key = "'tree'")
    public Map<String, List<CategoryResponse>> getCategoryTree() {
        Map<Long, Long> counts = productCounts();
        List<Category> roots = categoryRepository.findByParentIsNullOrderBySortOrderAsc();
        List<CategoryResponse> tree = roots.stream()
                .filter(c -> "ACTIVE".equals(c.getStatus()))
                .map(c -> toTreeNode(c, counts))
                .toList();
        return Map.of("categories", tree);
    }

    @Cacheable(cacheNames = CacheConfig.CATEGORIES_CACHE, key = "'featured'")
    public Map<String, List<CategoryResponse>> getFeaturedCategories() {
        Map<Long, Long> counts = productCounts();
        List<CategoryResponse> featured = categoryRepository
                .findByFeaturedTrueAndStatusOrderBySortOrderAsc("ACTIVE")
                .stream().map(c -> toResponse(c, null, counts)).toList();
        return Map.of("categories", featured);
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES_CACHE, allEntries = true)
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        validateUniqueName(request.getName(), null);
        String slug = uniqueSlug(request.getName());
        Category parent = resolveParent(request.getParentId());

        Category category = Category.builder()
                .name(request.getName().trim())
                .slug(slug)
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .parent(parent)
                .featured(Boolean.TRUE.equals(request.getFeatured()))
                .status(request.getStatus() != null ? request.getStatus().toUpperCase() : "ACTIVE")
                .sortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0)
                .build();
        return toResponse(categoryRepository.save(category));
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES_CACHE, allEntries = true)
    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = findById(id);
        validateUniqueName(request.getName(), id);
        Category parent = resolveParent(request.getParentId());
        if (parent != null && parent.getId().equals(id)) {
            throw new BadRequestException("A category cannot be its own parent");
        }
        if (isDescendant(parent, id)) {
            throw new BadRequestException("Cannot assign a descendant category as parent");
        }

        category.setName(request.getName().trim());
        category.setDescription(request.getDescription());
        category.setImageUrl(request.getImageUrl());
        category.setParent(parent);
        if (request.getFeatured() != null) category.setFeatured(request.getFeatured());
        if (request.getStatus() != null) category.setStatus(request.getStatus().toUpperCase());
        if (request.getSortOrder() != null) category.setSortOrder(request.getSortOrder());
        return toResponse(categoryRepository.save(category));
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES_CACHE, allEntries = true)
    @Transactional
    public CategoryResponse updateCategoryStatus(Long id, String status) {
        if (status == null || status.isBlank()) {
            throw new BadRequestException("Status is required");
        }
        String normalized = status.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized)) {
            throw new BadRequestException("Status must be ACTIVE or INACTIVE");
        }
        Category category = findById(id);
        category.setStatus(normalized);
        return toResponse(categoryRepository.save(category));
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES_CACHE, allEntries = true)
    @Transactional
    public void deleteCategory(Long id) {
        Category category = findById(id);
        long productCount = productCount(id);
        if (productCount > 0) {
            throw new BadRequestException("Cannot delete category: it has " + productCount + " product(s). Reassign them first.");
        }
        if (categoryRepository.countByParent_Id(id) > 0) {
            throw new BadRequestException("Cannot delete category: it has sub-categories. Delete them first.");
        }
        categoryRepository.delete(category);
    }

    private boolean isDescendant(Category candidate, Long ancestorId) {
        Category current = candidate;
        while (current != null) {
            if (current.getId().equals(ancestorId)) return true;
            current = current.getParent();
        }
        return false;
    }

    private Category resolveParent(Long parentId) {
        if (parentId == null) return null;
        return categoryRepository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));
    }

    private void validateUniqueName(String name, Long excludeId) {
        String normalized = name == null ? "" : name.trim();
        categoryRepository.findByNameIgnoreCase(normalized).ifPresent(existing -> {
            if (excludeId == null || !existing.getId().equals(excludeId)) {
                throw new BadRequestException("Category name already exists: " + normalized);
            }
        });
    }

    private String uniqueSlug(String name) {
        String base = SlugUtil.toSlug(name);
        String slug = base;
        int i = 1;
        while (categoryRepository.existsBySlug(slug)) {
            slug = base + "-" + (++i);
        }
        return slug;
    }

    private long productCount(Long categoryId) {
        var response = productClient.countByCategory(categoryId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return 0;
        }
        return response.getData().getOrDefault("count", 0L);
    }

    /**
     * Batch product counts for all categories in a single Feign call
     * (avoids N+1 remote calls when mapping category lists/trees).
     * Counts reflect ACTIVE products only.
     */
    private Map<Long, Long> productCounts() {
        var response = productClient.getCategoryDistribution();
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return Map.of();
        }
        Map<Long, Long> counts = new java.util.HashMap<>();
        for (Map<String, Object> row : response.getData()) {
            Object categoryId = row.get("categoryId");
            Object count = row.get("count");
            if (categoryId instanceof Number && count instanceof Number) {
                counts.put(((Number) categoryId).longValue(), ((Number) count).longValue());
            }
        }
        return counts;
    }

    private Category findById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private CategoryResponse toTreeNode(Category c, Map<Long, Long> counts) {
        List<CategoryResponse> children = c.getChildren() == null ? List.of()
                : c.getChildren().stream()
                .filter(ch -> "ACTIVE".equals(ch.getStatus()))
                .map(ch -> toTreeNode(ch, counts))
                .toList();
        return toResponse(c, children, counts);
    }

    private CategoryResponse toResponse(Category c) {
        return toResponse(c, null, null);
    }

    private CategoryResponse toResponse(Category c, List<CategoryResponse> children) {
        return toResponse(c, children, null);
    }

    private CategoryResponse toResponse(Category c, List<CategoryResponse> children, Map<Long, Long> counts) {
        long productCount = counts != null
                ? counts.getOrDefault(c.getId(), 0L)
                : productCount(c.getId());
        return CategoryResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .slug(c.getSlug())
                .description(c.getDescription())
                .image(c.getImageUrl())
                .parentId(c.getParent() != null ? c.getParent().getId() : null)
                .parentName(c.getParent() != null ? c.getParent().getName() : null)
                .featured(c.isFeatured())
                .status(c.getStatus())
                .sortOrder(c.getSortOrder())
                .productCount(productCount)
                .children(children)
                .createdAt(c.getCreatedAt())
                .build();
    }
}
