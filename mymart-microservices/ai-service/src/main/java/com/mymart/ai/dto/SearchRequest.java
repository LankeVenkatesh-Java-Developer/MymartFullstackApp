package com.mymart.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SearchRequest(
        @NotBlank(message = "Query is required")
        @Size(max = 500, message = "Query too long")
        String query
) {}
