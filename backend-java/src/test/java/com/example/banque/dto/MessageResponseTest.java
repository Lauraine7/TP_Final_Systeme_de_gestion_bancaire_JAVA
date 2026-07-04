package com.example.banque.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MessageResponseTest {

    @Test
    void testConstructor() {
        MessageResponse r = new MessageResponse("Hello");
        assertEquals("Hello", r.getMessage());
    }

    @Test
    void testSetAndGetMessage() {
        MessageResponse r = new MessageResponse("A");
        r.setMessage("B");
        assertEquals("B", r.getMessage());
    }
}
