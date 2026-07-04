package com.example.banque.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransferRequestTest {

    @Test
    void testNoArgsConstructor() {
        TransferRequest r = new TransferRequest();
        assertNull(r.getExpediteurId());
        assertNull(r.getDestinataireId());
        assertNull(r.getMontant());
    }

    @Test
    void testSettersAndGetters() {
        TransferRequest r = new TransferRequest();
        r.setExpediteurId(1L);
        r.setDestinataireId(2L);
        r.setMontant(500.0);

        assertEquals(1L, r.getExpediteurId());
        assertEquals(2L, r.getDestinataireId());
        assertEquals(500.0, r.getMontant());
    }
}
