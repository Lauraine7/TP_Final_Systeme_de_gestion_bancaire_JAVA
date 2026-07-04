package com.example.banque.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void testNoArgsConstructor() {
        User u = new User();
        assertNull(u.getId());
        assertNull(u.getEmail());
    }

    @Test
    void testParameterizedConstructor() {
        User u = new User("a@b.com", "pass", "USER");
        assertEquals("a@b.com", u.getEmail());
        assertEquals("pass", u.getPassword());
        assertEquals("USER", u.getRole());
    }

    @Test
    void testSettersAndGetters() {
        User u = new User();
        u.setId(1L);
        u.setEmail("x@y.com");
        u.setPassword("secret");
        u.setRole("ADMIN");

        assertEquals(1L, u.getId());
        assertEquals("x@y.com", u.getEmail());
        assertEquals("secret", u.getPassword());
        assertEquals("ADMIN", u.getRole());
    }

    @Test
    void testDefaultRole() {
        User u = new User();
        assertEquals("USER", u.getRole());
    }

    @Test
    void testCreatedAt() {
        User u = new User();
        assertNotNull(u.getCreatedAt());
        assertTrue(u.getCreatedAt().isBefore(LocalDateTime.now().plusSeconds(1)));
    }

    @Test
    void testAccountAssociation() {
        User u = new User();
        Account a = new Account();
        u.setAccount(a);
        assertSame(a, u.getAccount());
    }
}
