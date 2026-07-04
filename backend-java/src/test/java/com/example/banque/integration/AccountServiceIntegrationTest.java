package com.example.banque.integration;

import com.example.banque.model.Account;
import com.example.banque.service.AccountService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AccountServiceIntegrationTest {

    @Autowired
    private AccountService accountService;

    private Long accountId;

    @BeforeEach
    void setUp() {
        Account acc = accountService.createAccount("Alice", "Martin", "alice@test.com", "courant", "UBA", null);
        accountId = acc.getId();
    }

    @AfterEach
    void tearDown() {
        try {
            accountService.deleteAccount(accountId);
        } catch (Exception ignored) {}
    }

    @Test
    @Order(1)
    @DisplayName("INT-GEN-01: Création d'un compte courant UBA")
    void testCreateAccount() {
        Account acc = accountService.createAccount("Bob", "Dupont", "bob@test.com", "courant", "ECO", null);

        assertNotNull(acc.getId());
        assertEquals("Bob", acc.getNom());
        assertEquals("Dupont", acc.getPrenom());
        assertEquals("bob@test.com", acc.getEmail());
        assertEquals("courant", acc.getTypeCompte());
        assertEquals("ECO", acc.getCodeBanque());
        assertEquals(0.0, acc.getSolde());
        assertEquals("actif", acc.getStatut());
    }

    @Test
    @Order(2)
    @DisplayName("INT-GEN-02: Création d'un compte épargne")
    void testCreateEpargneAccount() {
        Account acc = accountService.createAccount("Charlie", "Durand", "charlie@test.com", "epargne", "AFB", null);

        assertEquals("epargne", acc.getTypeCompte());
    }

    @Test
    @Order(3)
    @DisplayName("INT-GEN-03: Rejet banque non supportée")
    void testRejectUnsupportedBank() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("X", "Y", "z@test.com", "courant", "XYZ", null));
    }

    @Test
    @Order(4)
    @DisplayName("INT-GEN-04: Rejet email dupliqué")
    void testRejectDuplicateEmail() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Alice2", "Martin2", "alice@test.com", "courant", "UBA", null));
    }

    @Test
    @Order(5)
    @DisplayName("INT-GEN-05: Consultation de compte par ID")
    void testGetAccount() {
        Account found = accountService.getAccount(accountId);

        assertNotNull(found);
        assertEquals("alice@test.com", found.getEmail());
    }

    @Test
    @Order(6)
    @DisplayName("INT-GEN-06: Liste de tous les comptes")
    void testGetAccounts() {
        List<Account> accounts = accountService.getAccounts();
        assertTrue(accounts.size() >= 1);
    }

    @Test
    @Order(7)
    @DisplayName("INT-GEN-07: Mise à jour partielle d'un compte")
    void testUpdateAccount() {
        Account updated = accountService.updateAccount(accountId, Map.of("statut", "suspendu", "nom", "AliceMod"));

        assertEquals("AliceMod", updated.getNom());
        assertEquals("suspendu", updated.getStatut());
        assertEquals("Martin", updated.getPrenom());
    }

    @Test
    @Order(8)
    @DisplayName("INT-GEN-08: Changement de statut")
    void testChangeStatus() {
        Account suspended = accountService.changeStatus(accountId, "suspendu");
        assertEquals("suspendu", suspended.getStatut());

        Account closed = accountService.changeStatus(accountId, "fermé");
        assertEquals("fermé", closed.getStatut());
    }

    @Test
    @Order(9)
    @DisplayName("INT-GEN-09: Rejet changement statut invalide")
    void testRejectInvalidStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.changeStatus(accountId, "bogus"));
    }

    @Test
    @Order(10)
    @DisplayName("INT-GEN-10: Suppression compte")
    void testDeleteAccount() {
        Account acc = accountService.createAccount("Temp", "User", "temp@test.com", "courant", "UBA", null);
        Long tempId = acc.getId();

        Account deleted = accountService.deleteAccount(tempId);

        assertNotNull(deleted);
        assertNull(accountService.getAccount(tempId));
    }

    @Test
    @Order(11)
    @DisplayName("INT-GEN-11: Rejet suppression banque centrale")
    void testRejectDeleteCentralBank() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deleteAccount(0L));
    }

    @Test
    @Order(12)
    @DisplayName("INT-GEN-12: Statistiques globales")
    void testStatistics() {
        long totalTx = accountService.getTotalTransactionsCount();
        double totalSolde = accountService.getTotalSolde();

        assertTrue(totalTx >= 0);
        assertTrue(totalSolde >= 0);
    }
}
