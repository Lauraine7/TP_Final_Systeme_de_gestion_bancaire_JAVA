package com.example.banque.integration;

import com.example.banque.model.Account;
import com.example.banque.model.Transaction;
import com.example.banque.service.AccountService;
import com.example.banque.service.TransactionService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TransactionServiceIntegrationTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountService accountService;

    private Long aliceId;
    private Long bobId;

    @BeforeEach
    void setUp() {
        Account alice = accountService.createAccount("Alice", "Test", "alice.t@test.com", "courant", "UBA", null);
        Account bob = accountService.createAccount("Bob", "Test", "bob.t@test.com", "courant", "UBA", null);
        aliceId = alice.getId();
        bobId = bob.getId();
    }

    @AfterEach
    void tearDown() {
        try { accountService.deleteAccount(aliceId); } catch (Exception ignored) {}
        try { accountService.deleteAccount(bobId); } catch (Exception ignored) {}
    }

    @Test
    @Order(1)
    @DisplayName("INT-TXN-01: Dépôt valide - augmente le solde")
    void testDeposit() {
        Transaction tx = transactionService.deposit(aliceId, 1000.0);

        assertNotNull(tx);
        assertEquals("depot", tx.getType());
        assertEquals(1000.0, tx.getMontant());
        assertEquals(1000.0, tx.getSoldeApres());

        Account alice = accountService.getAccount(aliceId);
        assertEquals(1000.0, alice.getSolde(), 0.001);
    }

    @Test
    @Order(2)
    @DisplayName("INT-TXN-02: Dépôt montant invalide")
    void testDepositInvalidAmount() {
        assertThrows(IllegalArgumentException.class, () -> transactionService.deposit(aliceId, -100.0));
        assertThrows(IllegalArgumentException.class, () -> transactionService.deposit(aliceId, 0.0));
    }

    @Test
    @Order(3)
    @DisplayName("INT-TXN-03: Retrait valide avec frais 1%")
    void testWithdraw() {
        transactionService.deposit(aliceId, 1000.0);

        Transaction tx = transactionService.withdraw(aliceId, 500.0);

        double expectedFee = Math.round(500.0 * 0.01);
        double expectedBalance = 1000.0 - (500.0 + expectedFee);

        assertNotNull(tx);
        assertTrue(tx.getType().contains("commission"));
        assertEquals(expectedFee, tx.getMontant());
        assertEquals(expectedFee, tx.getFrais());

        Account alice = accountService.getAccount(aliceId);
        assertEquals(expectedBalance, alice.getSolde(), 0.001);

        // Verify the retrait transaction was also created
        var txns = transactionService.getTransactions(aliceId);
        assertTrue(txns.stream().anyMatch(t -> "retrait".equals(t.getType())));
    }

    @Test
    @Order(4)
    @DisplayName("INT-TXN-04: Retrait solde insuffisant")
    void testWithdrawInsufficientBalance() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.withdraw(aliceId, 100.0));
    }

    @Test
    @Order(5)
    @DisplayName("INT-TXN-05: Transfert intra-banque sans frais")
    void testIntraBankTransfer() {
        transactionService.deposit(aliceId, 2000.0);

        Transaction tx = transactionService.transfer(aliceId, bobId, 500.0);

        assertEquals(0.0, tx.getFrais());
        assertTrue(tx.getType().contains("intra"));

        Account alice = accountService.getAccount(aliceId);
        Account bob = accountService.getAccount(bobId);
        assertEquals(1500.0, alice.getSolde(), 0.001);
        assertEquals(500.0, bob.getSolde(), 0.001);
    }

    @Test
    @Order(6)
    @DisplayName("INT-TXN-06: Transfert inter-banque avec frais 1%")
    void testInterBankTransfer() {
        Account carol = accountService.createAccount("Carol", "Test", "carol@test.com", "courant", "ECO", null);
        transactionService.deposit(aliceId, 2000.0);

        Transaction tx = transactionService.transfer(aliceId, carol.getId(), 500.0);

        double expectedFee = Math.round(500.0 * 0.01);
        assertEquals(expectedFee, tx.getFrais());
        assertTrue(tx.getType().contains("inter"));

        Account alice = accountService.getAccount(aliceId);
        Account carolAcc = accountService.getAccount(carol.getId());
        assertEquals(2000.0 - (500.0 + expectedFee), alice.getSolde(), 0.001);
        assertEquals(500.0, carolAcc.getSolde(), 0.001);
    }

    @Test
    @Order(7)
    @DisplayName("INT-TXN-07: Transfert solde insuffisant pour frais")
    void testTransferInsufficientForFee() {
        Account carol = accountService.createAccount("Carol", "Test", "carol2@test.com", "courant", "ECO", null);
        transactionService.deposit(aliceId, 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(aliceId, carol.getId(), 100.0));
    }

    @Test
    @Order(8)
    @DisplayName("INT-TXN-08: Transfert compte verrouillé")
    void testTransferInactiveAccount() {
        accountService.changeStatus(aliceId, "suspendu");

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(aliceId, bobId, 100.0));
    }

    @Test
    @Order(9)
    @DisplayName("INT-TXN-09: Historique des transactions")
    void testGetTransactions() {
        transactionService.deposit(aliceId, 500.0);
        transactionService.deposit(aliceId, 300.0);
        transactionService.withdraw(aliceId, 100.0);

        List<Transaction> txns = transactionService.getTransactions(aliceId);

        assertEquals(3, txns.size());
    }

    @Test
    @Order(10)
    @DisplayName("INT-TXN-10: Historique compte inexistant")
    void testGetTransactionsForUnknownAccount() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.getTransactions(99999L));
    }
}
