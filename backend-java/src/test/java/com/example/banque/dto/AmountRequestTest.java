package com.example.banque.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AmountRequestTest {

    @Test
    void testNoArgsConstructor() {
        AmountRequest r = new AmountRequest();
        assertNull(r.getMontant());
    }

    @Test
    void testSetAndGetMontant() {
        AmountRequest r = new AmountRequest();
        r.setMontant(250.0);
        assertEquals(250.0, r.getMontant());
    }
}
