package com.mymart.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Simple in-memory sliding-window rate limiter for the chat endpoint.
 * Keyed by user id (or IP for anonymous callers). Suitable for a single
 * instance; replace with Redis when running multiple replicas.
 */
@Slf4j
@Service
public class RateLimiterService {

    private final int requestsPerMinute;
    private final Map<String, CopyOnWriteArrayList<Instant>> hits = new ConcurrentHashMap<>();

    public RateLimiterService(@Value("${ai.chat.rate-limit.requests-per-minute:20}") int requestsPerMinute) {
        this.requestsPerMinute = requestsPerMinute;
    }

    /** @return true if the request is allowed, false if rate limited. */
    public boolean allow(String key) {
        Instant now = Instant.now();
        Instant windowStart = now.minusSeconds(60);
        CopyOnWriteArrayList<Instant> timestamps = hits.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>());
        timestamps.removeIf(t -> t.isBefore(windowStart));
        if (timestamps.size() >= requestsPerMinute) {
            log.warn("AI chat rate limit exceeded for key {}", key);
            return false;
        }
        timestamps.add(now);
        return true;
    }
}
