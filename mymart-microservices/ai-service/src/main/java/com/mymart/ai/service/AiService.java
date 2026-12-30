package com.mymart.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.ai.client.CatalogClient;
import com.mymart.ai.client.dto.ProductSummary;
import com.mymart.ai.context.AiUserContext;
import com.mymart.ai.context.ProductCollector;
import com.mymart.ai.dto.ChatResponse;
import com.mymart.ai.llm.LlmService;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private final LlmService llmService;
    private final CatalogClient catalogClient;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<ChatClient> chatClientProvider;

    private static final String BASE_ASSISTANT_PROMPT = """
            You are MyMart Assistant, the shopping and store-support assistant for the MyMart e-commerce app.
            Rules:
            - ALWAYS use the provided tools to fetch real product, order, seller or admin data. Never invent
              prices, stock, discounts, order statuses or policies.
            - Product and order details returned by tools are real database records; present them faithfully.
            - You are read-only: you cannot place orders, change carts, process payments or modify any data.
              If the user asks for such an action, explain they must do it themselves in the app.
            - Keep answers concise (under 120 words) and friendly. Use simple language.
            - When tools return products, briefly summarize them; the app renders product cards automatically,
              so do not paste long product lists.
            - If a tool reports missing permissions or login required, relay that clearly.""";

    private static final String ROLE_PROMPTS = """
            Current user role: %s.
            - CUSTOMER: help with product search, recommendations, order status, shipping/returns and navigation.
            - SELLER: additionally help with the seller profile and explain seller dashboard features
              (product listings, inventory, orders). Never expose another seller's data.
            - ADMIN: additionally help interpret dashboard statistics and reports. Never expose customer PII
              beyond what the admin tools return.""";

    private static final String SEARCH_PARSE_PROMPT = """
            You convert a shopper's natural-language product search into JSON filters for an e-commerce catalog.
            Reply with ONLY a JSON object, no markdown, in this exact shape:
            {"keywords":"space separated product keywords","maxPrice":number_or_null,"category":"category name or null"}
            Examples:
            - "cheap wireless headphones under 2000" -> {"keywords":"wireless headphones","maxPrice":2000,"category":null}
            - "red running shoes for men" -> {"keywords":"running shoes men","maxPrice":null,"category":null}
            - "laptops in electronics" -> {"keywords":"laptop","maxPrice":null,"category":"Electronics"}
            If unsure, put the raw query words in keywords and null for the rest.""";

    // ------------------------------------------------------------------
    // Chat assistant
    // ------------------------------------------------------------------

    public ChatResponse chat(String conversationId, String message) {
        String convId = (conversationId == null || conversationId.isBlank())
                ? UUID.randomUUID().toString() : conversationId;
        ChatClient client = chatClientProvider.getIfAvailable();
        if (client == null) {
            return new ChatResponse(convId,
                    "The AI assistant is not configured yet. Please add a GROQ_API_KEY or GEMINI_API_KEY "
                            + "to enable it. In the meantime, try the smart product search!",
                    List.of(), false);
        }

        AiUserContext ctx = AiUserContext.get();
        String role = ctx != null && ctx.getRole() != null ? ctx.getRole() : "CUSTOMER";
        String systemPrompt = BASE_ASSISTANT_PROMPT + "\n" + ROLE_PROMPTS.formatted(role);

        ProductCollector.clear();
        try {
            String reply = client.prompt()
                    .system(systemPrompt)
                    .user(message)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, convId))
                    .call()
                    .content();
            List<ProductSummary> products = ProductCollector.drain(6);
            return new ChatResponse(convId,
                    reply != null ? reply : "Sorry, I couldn't generate a response. Please try again.",
                    products, true);
        } catch (Exception e) {
            log.warn("AI chat request failed: {}", e.getMessage());
            ProductCollector.clear();
            return new ChatResponse(convId,
                    "The AI assistant is temporarily unavailable. Please try again later.",
                    List.of(), false);
        }
    }

    // ------------------------------------------------------------------
    // Smart search: NL query -> LLM-parsed filters -> catalog lookup
    // ------------------------------------------------------------------

    public Map<String, Object> smartSearch(String query, int limit) {
        ParsedQuery parsed = parseQuery(query);
        Long categoryId = resolveCategoryId(parsed.category());

        ApiResponse<PageResponse<ProductSummary>> response = catalogClient.searchProducts(
                parsed.keywords(), "ACTIVE", categoryId, 1, Math.min(Math.max(limit, 1), 50));

        List<ProductSummary> products = new ArrayList<>();
        if (response != null && response.isSuccess() && response.getData() != null
                && response.getData().getContent() != null) {
            products = response.getData().getContent().stream()
                    .filter(p -> parsed.maxPrice() == null
                            || (p.getPrice() != null && p.getPrice().compareTo(parsed.maxPrice()) <= 0))
                    .limit(limit)
                    .collect(Collectors.toList());
        }

        // If the LLM interpretation returned nothing, retry with the raw query.
        if (products.isEmpty() && !parsed.keywords().equalsIgnoreCase(query.trim())) {
            ApiResponse<PageResponse<ProductSummary>> fallback = catalogClient.searchProducts(
                    query.trim(), "ACTIVE", null, 1, Math.min(Math.max(limit, 1), 50));
            if (fallback != null && fallback.isSuccess() && fallback.getData() != null
                    && fallback.getData().getContent() != null) {
                products = fallback.getData().getContent().stream()
                        .filter(p -> parsed.maxPrice() == null
                                || (p.getPrice() != null && p.getPrice().compareTo(parsed.maxPrice()) <= 0))
                        .limit(limit)
                        .collect(Collectors.toList());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("query", query);
        result.put("keywords", parsed.keywords());
        result.put("category", parsed.category());
        result.put("maxPrice", parsed.maxPrice());
        result.put("aiPowered", parsed.aiPowered());
        result.put("products", products);
        result.put("total", products.size());
        return result;
    }

    private ParsedQuery parseQuery(String query) {
        String trimmed = query.trim();
        if (!llmService.isAvailable()) {
            return new ParsedQuery(trimmed, null, null, false);
        }
        Optional<String> raw = llmService.chat(SEARCH_PARSE_PROMPT,
                "Convert this search to JSON: " + trimmed);
        if (raw.isEmpty()) {
            return new ParsedQuery(trimmed, null, null, false);
        }
        try {
            // Tolerate markdown fences or surrounding text.
            String json = raw.get().replaceAll("(?s)^```(?:json)?|```$", "").trim();
            int start = json.indexOf('{');
            int end = json.lastIndexOf('}');
            if (start >= 0 && end > start) {
                json = json.substring(start, end + 1);
            }
            JsonNode node = objectMapper.readTree(json);
            String keywords = node.path("keywords").asText(trimmed);
            if (keywords.isBlank()) keywords = trimmed;
            BigDecimal maxPrice = node.path("maxPrice").isNumber()
                    ? node.path("maxPrice").decimalValue() : null;
            String category = node.path("category").isTextual()
                    && !node.path("category").asText().isBlank()
                    ? node.path("category").asText() : null;
            return new ParsedQuery(keywords, maxPrice, category, true);
        } catch (Exception e) {
            log.warn("Failed to parse LLM search response, using raw query: {}", e.getMessage());
            return new ParsedQuery(trimmed, null, null, false);
        }
    }

    private Long resolveCategoryId(String categoryName) {
        if (categoryName == null || categoryName.isBlank()) return null;
        try {
            ApiResponse<Map<Long, String>> response = catalogClient.getCategoryMap();
            if (response == null || !response.isSuccess() || response.getData() == null) return null;
            String wanted = categoryName.toLowerCase();
            return response.getData().entrySet().stream()
                    .filter(e -> e.getValue() != null
                            && (e.getValue().equalsIgnoreCase(categoryName)
                                || e.getValue().toLowerCase().contains(wanted)))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Category resolution failed: {}", e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Recommendations: same category first, top sellers as fallback
    // ------------------------------------------------------------------

    public Map<String, Object> recommendations(Long productId, int limit) {
        int size = Math.min(Math.max(limit, 1), 20);
        List<ProductSummary> products = new ArrayList<>();
        String reason = "Customers also viewed";

        ApiResponse<ProductSummary> productResponse = catalogClient.getProduct(productId);
        ProductSummary current = (productResponse != null && productResponse.isSuccess())
                ? productResponse.getData() : null;

        if (current != null && current.getCategoryId() != null) {
            ApiResponse<PageResponse<ProductSummary>> response = catalogClient.searchProducts(
                    null, "ACTIVE", current.getCategoryId(), 1, size + 1);
            if (response != null && response.isSuccess() && response.getData() != null
                    && response.getData().getContent() != null) {
                products = response.getData().getContent().stream()
                        .filter(p -> !p.getId().equals(productId))
                        .limit(size)
                        .collect(Collectors.toList());
                reason = "More from " + categoryName(current.getCategoryId()) + " category";
            }
        }

        if (products.isEmpty()) {
            ApiResponse<List<ProductSummary>> top = catalogClient.getTopProducts(size);
            if (top != null && top.isSuccess() && top.getData() != null) {
                products = top.getData().stream()
                        .filter(p -> !p.getId().equals(productId))
                        .limit(size)
                        .collect(Collectors.toList());
                reason = "Popular right now";
            }
        }

        // Sort by rating desc, then review count desc for a sensible default order.
        products.sort(Comparator
                .comparing((ProductSummary p) -> p.getRating() != null ? p.getRating() : BigDecimal.ZERO)
                .reversed()
                .thenComparing(p -> p.getReviewCount() != null ? p.getReviewCount() : 0, Comparator.reverseOrder()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productId", productId);
        result.put("reason", reason);
        result.put("products", products);
        return result;
    }

    private String categoryName(Long categoryId) {
        try {
            ApiResponse<Map<Long, String>> response = catalogClient.getCategoryMap();
            if (response != null && response.isSuccess() && response.getData() != null) {
                return response.getData().getOrDefault(categoryId, "related");
            }
        } catch (Exception ignored) {
        }
        return "related";
    }

    public Map<String, Object> status() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("available", llmService.isAvailable());
        result.put("providers", llmService.configuredProviders());
        return result;
    }

    private record ParsedQuery(String keywords, BigDecimal maxPrice, String category, boolean aiPowered) {}
}
