package com.mymart.ai.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterServiceTest {

    @Test
    void allowsRequestsUpToLimit() {
        RateLimiterService limiter = new RateLimiterService(3);
        assertTrue(limiter.allow("user:1"));
        assertTrue(limiter.allow("user:1"));
        assertTrue(limiter.allow("user:1"));
        assertFalse(limiter.allow("user:1"));
    }

    @Test
    void tracksKeysIndependently() {
        RateLimiterService limiter = new RateLimiterService(1);
        assertTrue(limiter.allow("user:1"));
        assertFalse(limiter.allow("user:1"));
        assertTrue(limiter.allow("user:2"));
    }
}
