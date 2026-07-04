package com.example.banque.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {

    @Test
    void testNoArgsConstructor() {
        Transaction t = new Transaction();
        assertNull(t.getId());
        assertNull(t.getType());
        assertNull(t.getMontant());
        assertNotNull(t.getDate());
    }

    @Test
    void testParameterizedConstructor() {
        Transaction t = new Transaction("depot", 1000.0, 5.0, 995.0);
        assertEquals("depot", t.getType());
        assertEquals(1000.0, t.getMontant());
        assertEquals(5.0, t.getFrais());
        assertEquals(995.0, t.getSoldeApres());
    }

    @Test
    void testSettersAndGetters() {
        Transaction t = new Transaction();
        t.setId(1L);
        t.setType("retrait");
        t.setMontant(200.0);
        t.setFrais(10.0);
        t.setSoldeApres(790.0);
        t.setDestinataireId(2L);
        t.setExpediteurId(3L);
        t.setBanqueTiers("UBA");
        t.setMontantOriginal(210.0);

        assertEquals(1L, t.getId());
        assertEquals("retrait", t.getType());
        assertEquals(200.0, t.getMontant());
        assertEquals(10.0, t.getFrais());
        assertEquals(790.0, t.getSoldeApres());
        assertEquals(2L, t.getDestinataireId());
        assertEquals(3L, t.getExpediteurId());
        assertEquals("UBA", t.getBanqueTiers());
        assertEquals(210.0, t.getMontantOriginal());
    }

    @Test
    void testAccountAssociation() {
        Transaction t = new Transaction();
        Account a = new Account();
        t.setAccount(a);
        assertSame(a, t.getAccount());
    }

    @Test
    void testDateIsSetByDefault() {
        Transaction t = new Transaction();
        assertNotNull(t.getDate());
        assertTrue(t.getDate().isBefore(LocalDateTime.now().plusSeconds(1)));
    }
}
