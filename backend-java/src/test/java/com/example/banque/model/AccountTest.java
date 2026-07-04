package com.example.banque.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AccountTest {

    @Test
    void testNoArgsConstructor() {
        Account a = new Account();
        assertNull(a.getId());
        assertNull(a.getNom());
    }

    @Test
    void testParameterizedConstructor() {
        Account a = new Account("Jean", "Dupont", "j@d.com", "courant", "UBA");
        assertEquals("Jean", a.getNom());
        assertEquals("Dupont", a.getPrenom());
        assertEquals("j@d.com", a.getEmail());
        assertEquals("courant", a.getTypeCompte());
        assertEquals("UBA", a.getCodeBanque());
    }

    @Test
    void testSettersAndGetters() {
        Account a = new Account();
        a.setId(1L);
        a.setNom("Nom");
        a.setPrenom("Prenom");
        a.setEmail("e@mail.com");
        a.setTypeCompte("epargne");
        a.setCodeBanque("ECO");
        a.setSolde(500.0);
        a.setStatut("suspendu");

        assertEquals(1L, a.getId());
        assertEquals("Nom", a.getNom());
        assertEquals("Prenom", a.getPrenom());
        assertEquals("e@mail.com", a.getEmail());
        assertEquals("epargne", a.getTypeCompte());
        assertEquals("ECO", a.getCodeBanque());
        assertEquals(500.0, a.getSolde());
        assertEquals("suspendu", a.getStatut());
    }

    @Test
    void testDefaults() {
        Account a = new Account();
        assertEquals("courant", a.getTypeCompte());
        assertEquals("UBA", a.getCodeBanque());
        assertEquals(0.0, a.getSolde());
        assertEquals("actif", a.getStatut());
        assertNotNull(a.getDateCreation());
        assertNotNull(a.getTransactions());
        assertTrue(a.getTransactions().isEmpty());
    }

    @Test
    void testTransactionManagement() {
        Account a = new Account();
        Transaction t = new Transaction();
        a.addTransaction(t);
        assertEquals(1, a.getTransactions().size());
        assertSame(a, t.getAccount());

        a.removeTransaction(t);
        assertTrue(a.getTransactions().isEmpty());
        assertNull(t.getAccount());
    }

    @Test
    void testUserAssociation() {
        Account a = new Account();
        User u = new User();
        a.setUser(u);
        assertSame(u, a.getUser());
    }

    @Test
    void testDateCreation() {
        Account a = new Account();
        assertNotNull(a.getDateCreation());
        assertTrue(a.getDateCreation().isBefore(LocalDateTime.now().plusSeconds(1)));
    }
}
