package com.mymart.product.internal;

import com.mymart.category.entity.Category;
import com.mymart.category.repository.CategoryRepository;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import com.mymart.product.client.dto.CategorySummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * In-process replacement for the former Feign CategoryClient. Category data is
 * read directly from the categories table (same database) inside catalog-service.
 */
@Component
@RequiredArgsConstructor
public class CategoryCatalogAdapter {

    private final CategoryRepository categoryRepository;

    public ApiResponse<CategorySummary> getCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        return ApiResponse.success(toSummary(category));
    }

    public ApiResponse<List<CategorySummary>> getCategoriesByIds(List<Long> ids) {
        List<CategorySummary> summaries = categoryRepository.findAllById(ids).stream()
                .map(this::toSummary)
                .toList();
        return ApiResponse.success(summaries);
    }

    public ApiResponse<List<Long>> getDescendantIds(Long id) {
        List<Category> all = categoryRepository.findAll();
        Map<Long, List<Category>> childrenByParent = all.stream()
                .filter(c -> c.getParent() != null)
                .collect(Collectors.groupingBy(c -> c.getParent().getId()));
        List<Long> ids = new ArrayList<>();
        Deque<Long> stack = new ArrayDeque<>();
        stack.push(id);
        while (!stack.isEmpty()) {
            Long current = stack.pop();
            if (!ids.contains(current)) {
                ids.add(current);
                List<Category> children = childrenByParent.getOrDefault(current, List.of());
                children.forEach(child -> stack.push(child.getId()));
            }
        }
        return ApiResponse.success(ids);
    }

    private CategorySummary toSummary(Category c) {
        return CategorySummary.builder()
                .id(c.getId())
                .name(c.getName())
                .slug(c.getSlug())
                .status(c.getStatus())
                .build();
    }
}
