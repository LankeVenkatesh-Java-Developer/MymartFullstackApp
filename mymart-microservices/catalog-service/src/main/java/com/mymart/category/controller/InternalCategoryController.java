package com.mymart.category.controller;

import com.mymart.category.dto.CategoryResponse;
import com.mymart.category.dto.CategorySummary;
import com.mymart.category.entity.Category;
import com.mymart.category.repository.CategoryRepository;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Internal service-to-service endpoints (not routed by the API gateway).
 * Used by product-service, order-service, cart-service etc. via Feign.
 */
@RestController
@RequestMapping("/internal/categories")
@RequiredArgsConstructor
@Tag(name = "Internal Categories", description = "Service-to-service category lookups")
public class InternalCategoryController {

    private final CategoryRepository categoryRepository;

    @GetMapping("/{id}")
    @Operation(summary = "Get category summary by ID (internal)")
    public ResponseEntity<ApiResponse<CategorySummary>> getById(@PathVariable Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        return ResponseEntity.ok(ApiResponse.success(toSummary(category)));
    }

    @GetMapping("/by-ids")
    @Operation(summary = "Get multiple category summaries by IDs (internal)")
    public ResponseEntity<ApiResponse<List<CategorySummary>>> getByIds(@RequestParam List<Long> ids) {
        List<CategorySummary> summaries = categoryRepository.findAllById(ids).stream()
                .map(this::toSummary)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(summaries));
    }

    @GetMapping("/map")
    @Operation(summary = "Get id->name map for all categories (internal)")
    public ResponseEntity<ApiResponse<Map<Long, String>>> getCategoryMap() {
        Map<Long, String> map = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        return ResponseEntity.ok(ApiResponse.success(map));
    }

    @GetMapping("/{id}/descendants")
    @Operation(summary = "Get category ID plus all descendant IDs (internal)")
    public ResponseEntity<ApiResponse<List<Long>>> getDescendantIds(@PathVariable Long id) {
        List<Category> all = categoryRepository.findAll();
        Map<Long, List<Category>> childrenByParent = all.stream()
                .filter(c -> c.getParent() != null)
                .collect(Collectors.groupingBy(c -> c.getParent().getId()));
        List<Long> ids = new java.util.ArrayList<>();
        java.util.Deque<Long> stack = new java.util.ArrayDeque<>();
        stack.push(id);
        while (!stack.isEmpty()) {
            Long current = stack.pop();
            if (!ids.contains(current)) {
                ids.add(current);
                List<Category> children = childrenByParent.getOrDefault(current, List.of());
                children.forEach(child -> stack.push(child.getId()));
            }
        }
        return ResponseEntity.ok(ApiResponse.success(ids));
    }

    private CategorySummary toSummary(Category c) {
        return CategorySummary.builder()
                .id(c.getId())
                .name(c.getName())
                .slug(c.getSlug())
                .status(c.getStatus())
                .parentId(c.getParent() != null ? c.getParent().getId() : null)
                .build();
    }
}
