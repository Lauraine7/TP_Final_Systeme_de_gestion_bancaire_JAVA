package com.example.banque.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoginResponseTest {

    private final LoginResponse r = new LoginResponse("tok", 1L, "a@b.com", "USER", 10L);

    @Test
    void testConstructor() {
        assertEquals("tok", r.getToken());
        assertEquals(1L, r.getId());
        assertEquals("a@b.com", r.getEmail());
        assertEquals("USER", r.getRole());
        assertEquals(10L, r.getAccountId());
    }

    @Test
    void testSetters() {
        r.setToken("newTok");
        r.setId(2L);
        r.setEmail("b@c.com");
        r.setRole("ADMIN");
        r.setAccountId(20L);

        assertEquals("newTok", r.getToken());
        assertEquals(2L, r.getId());
        assertEquals("b@c.com", r.getEmail());
        assertEquals("ADMIN", r.getRole());
        assertEquals(20L, r.getAccountId());
    }
}
