package com.example.banque.security;

import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;

class JwtUserDetailsTest {

    private final JwtUserDetails details = new JwtUserDetails(1L, "user@test.com", "USER", 10L);

    @Test
    void testConstructorAndGetters() {
        assertEquals(1L, details.getId());
        assertEquals("user@test.com", details.getUsername());
        assertEquals("USER", details.getRole());
        assertEquals(10L, details.getAccountId());
    }

    @Test
    void testNullAccountId() {
        JwtUserDetails d = new JwtUserDetails(2L, "a@b.com", "ADMIN", null);
        assertNull(d.getAccountId());
    }

    @Test
    void testAuthorities() {
        Collection<?> auths = details.getAuthorities();
        assertNotNull(auths);
        assertTrue(auths.isEmpty());
    }

    @Test
    void testPasswordIsNull() {
        assertNull(details.getPassword());
    }

    @Test
    void testAccountStates() {
        assertTrue(details.isAccountNonExpired());
        assertTrue(details.isAccountNonLocked());
        assertTrue(details.isCredentialsNonExpired());
        assertTrue(details.isEnabled());
    }
}
