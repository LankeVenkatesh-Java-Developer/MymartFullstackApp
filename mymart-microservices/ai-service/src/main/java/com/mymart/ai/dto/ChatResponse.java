package com.mymart.ai.dto;

import com.mymart.ai.client.dto.ProductSummary;

import java.util.List;

/**
 * Response contract for POST /api/ai/chat.
 * {@code products} contains real catalog products surfaced by AI tools so the
 * frontend can render product cards inside the chat.
 */
public record ChatResponse(
        String conversationId,
        String message,
        List<ProductSummary> products,
        boolean aiPowered
) {}
