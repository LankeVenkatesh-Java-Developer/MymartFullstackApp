package com.mymart.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        String conversationId,
        @NotBlank(message = "Message is required")
        @Size(max = 2000, message = "Message too long")
        String message
) {}
