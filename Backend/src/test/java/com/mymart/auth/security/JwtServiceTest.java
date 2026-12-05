package com.mymart.auth.security;

import com.mymart.user.entity.Role;
import com.mymart.user.entity.User;
import com.mymart.user.entity.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
                "test-secret-key-that-is-at-least-32-bytes-long!!",
                900_000L,   // 15 min
                604_800_000L // 7 days
        );
        user = User.builder()
                .id(1L)
                .firstName("John")
                .lastName("Doe")
                .email("john@example.com")
                .mobile("9876543210")
                .role(Role.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void generateAccessToken_andValidate() {
        String token = jwtService.generateAccessToken(user);
        assertTrue(jwtService.validateToken(token));
        assertTrue(jwtService.isAccessToken(token));
        assertEquals(1L, jwtService.getUserId(token));
        assertEquals("CUSTOMER", jwtService.getRole(token));
    }

    @Test
    void generateRefreshToken_hasRefreshType() {
        String token = jwtService.generateRefreshToken(user);
        assertTrue(jwtService.validateToken(token));
        assertFalse(jwtService.isAccessToken(token));
        assertEquals("refresh", jwtService.getTokenType(token));
    }

    @Test
    void invalidToken_failsValidation() {
        assertFalse(jwtService.validateToken("invalid.token.here"));
    }

    @Test
    void tamperedToken_failsValidation() {
        String token = jwtService.generateAccessToken(user);
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";
        assertFalse(jwtService.validateToken(tampered));
    }

    @Test
    void shortSecret_throwsException() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("short", 1000L, 1000L));
    }
}
