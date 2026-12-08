package com.mymart.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryRequest {

    @NotBlank(message = "Category name is required")
    @Size(max = 100)
    private String name;

    private String description;

    private String imageUrl;

    private Long parentId;

    private Boolean featured;

    private String status;

    private Integer sortOrder;
}
