package com.mymart.ai.controller;

import com.mymart.ai.context.AiUserContext;
import com.mymart.ai.dto.ChatRequest;
import com.mymart.ai.dto.ChatResponse;
import com.mymart.ai.dto.SearchRequest;
import com.mymart.ai.service.AiService;
import com.mymart.ai.service.RateLimiterService;
import com.mymart.common.exception.TooManyRequestsException;
import com.mymart.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Tag(name = "AI", description = "AI-powered shopping assistant, smart search and recommendations")
public class AiController {

    private final AiService aiService;
    private final RateLimiterService rateLimiterService;

    @GetMapping("/status")
    @Operation(summary = "Check which AI providers are configured")
    public ResponseEntity<ApiResponse<Map<String, Object>>> status() {
        return ResponseEntity.ok(ApiResponse.success(aiService.status()));
    }

    @PostMapping("/chat")
    @Operation(summary = "Chat with the AI assistant (requires auth). Supports conversationId for memory.")
    public ResponseEntity<ApiResponse<ChatResponse>> chat(
            @Valid @RequestBody ChatRequest request,
            HttpServletRequest httpRequest) {

        String rateKey = "user:" + currentUserIdOrIp(httpRequest);
        if (!rateLimiterService.allow(rateKey)) {
            throw new TooManyRequestsException("Too many AI requests. Please wait a minute and try again.");
        }

        AiUserContext.set(buildUserContext(httpRequest));
        try {
            ChatResponse response = aiService.chat(request.conversationId(), request.message());
            return ResponseEntity.ok(ApiResponse.success(response));
        } finally {
            AiUserContext.clear();
        }
    }

    @PostMapping("/search")
    @Operation(summary = "Natural-language product search (public)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> search(
            @Valid @RequestBody SearchRequest request,
            @RequestParam(defaultValue = "12") int limit) {
        return ResponseEntity.ok(ApiResponse.success(aiService.smartSearch(request.query(), limit)));
    }

    @GetMapping("/recommendations")
    @Operation(summary = "Product recommendations (public)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> recommendations(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(ApiResponse.success(aiService.recommendations(productId, limit)));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private AiUserContext buildUserContext(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = null;
        String role = null;
        if (auth != null && auth.isAuthenticated()) {
            try {
                userId = Long.parseLong(auth.getName());
            } catch (NumberFormatException ignored) {
                // principal is not a numeric user id
            }
            role = auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(a -> a.startsWith("ROLE_"))
                    .map(a -> a.substring(5))
                    .findFirst()
                    .orElse("CUSTOMER");
        }
        String authHeader = request.getHeader("Authorization");
        String jwt = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7) : null;
        return new AiUserContext(userId, role, jwt);
    }

    private String currentUserIdOrIp(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getName() != null) {
            return auth.getName();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded != null ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
    }
}
