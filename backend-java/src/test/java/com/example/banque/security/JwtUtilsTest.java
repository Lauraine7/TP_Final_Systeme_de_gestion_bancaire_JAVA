package com.example.banque.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsTest {

    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils("mySecretKeyForTesting12345678901234567890", 3600000L);
    }

    @Test
    void testGenerateAndValidateToken() {
        String token = jwtUtils.generateJwtToken(1L, "test@test.com", "USER", 10L);
        assertNotNull(token);
        assertTrue(jwtUtils.validateJwtToken(token));
    }

    @Test
    void testInvalidToken() {
        assertFalse(jwtUtils.validateJwtToken("invalid.token.here"));
        assertFalse(jwtUtils.validateJwtToken(""));
        assertFalse(jwtUtils.validateJwtToken(null));
    }

    @Test
    void testGetClaimsFromJwt() {
        String token = jwtUtils.generateJwtToken(5L, "user@mail.com", "ADMIN", 20L);
        Claims claims = jwtUtils.getClaimsFromJwt(token);

        assertEquals("5", claims.getSubject());
        assertEquals("user@mail.com", claims.get("email", String.class));
        assertEquals("ADMIN", claims.get("role", String.class));
        assertEquals(20L, claims.get("accountId", Long.class).longValue());
    }

    @Test
    void testTokenWithNullAccountId() {
        String token = jwtUtils.generateJwtToken(3L, "noacc@mail.com", "USER", null);
        Claims claims = jwtUtils.getClaimsFromJwt(token);
        assertNull(claims.get("accountId", Long.class));
    }
}
