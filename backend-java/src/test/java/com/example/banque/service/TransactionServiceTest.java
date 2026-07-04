package com.example.banque.service;

import com.example.banque.model.Account;
import com.example.banque.model.Transaction;
import com.example.banque.repository.AccountRepository;
import com.example.banque.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountService accountService;

    @InjectMocks
    private TransactionService transactionService;

    private Account createAccount(Long id, String codeBanque, String statut, double solde) {
        Account a = new Account("Nom", "Prenom", "email@test.com", "courant", codeBanque);
        a.setId(id);
        a.setStatut(statut);
        a.setSolde(solde);
        return a;
    }

    // ── deposit ────────────────────────────────────────────────

    @Test
    void deposit_ShouldThrowWhenMontantNull() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1L, null));
        assertTrue(ex.getMessage().contains("supérieur à 0"));
    }

    @Test
    void deposit_ShouldThrowWhenMontantZero() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1L, 0.0));
        assertTrue(ex.getMessage().contains("supérieur à 0"));
    }

    @Test
    void deposit_ShouldThrowWhenMontantNegative() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1L, -50.0));
        assertTrue(ex.getMessage().contains("supérieur à 0"));
    }

    @Test
    void deposit_ShouldThrowWhenAccountNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1L, 100.0));
        assertTrue(ex.getMessage().contains("introuvable"));
    }

    @Test
    void deposit_ShouldThrowWhenAccountInactive() {
        Account account = createAccount(1L, "UBA", "suspendu", 500.0);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1L, 100.0));
        assertTrue(ex.getMessage().contains("Opération impossible"));
    }

    @Test
    void deposit_ShouldUpdateBalanceAndCreateTransaction() {
        Account account = createAccount(1L, "UBA", "actif", 500.0);
        Transaction savedTx = new Transaction("depot", 100.0, 0.0, 600.0);
        savedTx.setAccount(account);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            tx.setId(1L);
            return tx;
        });

        Transaction result = transactionService.deposit(1L, 100.0);

        assertEquals(600.0, account.getSolde(), 0.001);
        assertEquals("depot", result.getType());
        assertEquals(100.0, result.getMontant());
        assertEquals(600.0, result.getSoldeApres());
        assertEquals(0.0, result.getFrais());
    }

    // ── withdraw ───────────────────────────────────────────────

    @Test
    void withdraw_ShouldThrowWhenMontantInvalid() {
        assertThrows(IllegalArgumentException.class, () -> transactionService.withdraw(1L, null));
        assertThrows(IllegalArgumentException.class, () -> transactionService.withdraw(1L, 0.0));
        assertThrows(IllegalArgumentException.class, () -> transactionService.withdraw(1L, -10.0));
    }

    @Test
    void withdraw_ShouldThrowWhenAccountNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> transactionService.withdraw(1L, 100.0));
    }

    @Test
    void withdraw_ShouldThrowWhenAccountInactive() {
        Account account = createAccount(1L, "UBA", "fermé", 500.0);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        assertThrows(IllegalArgumentException.class, () -> transactionService.withdraw(1L, 100.0));
    }

    @Test
    void withdraw_ShouldThrowWhenInsufficientBalance() {
        Account account = createAccount(1L, "UBA", "actif", 10.0);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.withdraw(1L, 100.0));
        assertTrue(ex.getMessage().contains("Solde insuffisant"));
    }

    @Test
    void withdraw_ShouldDeductAmountPlusFeeAndCreditCentralBank() {
        Account account = createAccount(1L, "UBA", "actif", 500.0);
        Account central = createAccount(0L, "CENTRAL", "actif", 1000.0);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountService.ensureCentralBank()).thenReturn(central);
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transaction result = transactionService.withdraw(1L, 200.0);

        double fee = Math.round(200.0 * 0.01);
        double expectedDeduction = 200.0 + fee;

        assertEquals(500.0 - expectedDeduction, account.getSolde(), 0.001);
        assertEquals(1000.0 + fee, central.getSolde(), 0.001);
        // The method returns the commission transaction, verify the withdrawal was also saved
        assertEquals("commission_retrait", result.getType());
        assertEquals(fee, result.getMontant());

        verify(transactionRepository, times(2)).save(any(Transaction.class));
    }

    // ── transfer ───────────────────────────────────────────────

    @Test
    void transfer_ShouldThrowWhenInvalidArgs() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(null, 2L, 100.0));
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, null, 100.0));
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, null));
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, -50.0));
    }

    @Test
    void transfer_ShouldThrowWhenSameAccount() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 1L, 100.0));
        assertTrue(ex.getMessage().contains("différents"));
    }

    @Test
    void transfer_ShouldThrowWhenExpediteurNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, 100.0));
    }

    @Test
    void transfer_ShouldThrowWhenDestinataireNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(createAccount(1L, "UBA", "actif", 500.0)));
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, 100.0));
    }

    @Test
    void transfer_ShouldThrowWhenExpediteurInactive() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(createAccount(1L, "UBA", "fermé", 500.0)));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(createAccount(2L, "UBA", "actif", 100.0)));

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, 100.0));
    }

    @Test
    void transfer_ShouldThrowWhenDestinataireInactive() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(createAccount(1L, "UBA", "actif", 500.0)));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(createAccount(2L, "UBA", "fermé", 100.0)));

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, 100.0));
    }

    @Test
    void transfer_ShouldThrowWhenInsufficientBalance() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(createAccount(1L, "UBA", "actif", 10.0)));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(createAccount(2L, "UBA", "actif", 100.0)));

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1L, 2L, 100.0));
    }

    @Test
    void transfer_ShouldTransferIntraBankWithoutFee() {
        Account exp = createAccount(1L, "UBA", "actif", 500.0);
        Account dest = createAccount(2L, "UBA", "actif", 100.0);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(exp));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(dest));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transaction result = transactionService.transfer(1L, 2L, 150.0);

        assertEquals(350.0, exp.getSolde(), 0.001);
        assertEquals(250.0, dest.getSolde(), 0.001);
        assertEquals(0.0, result.getFrais());
        assertTrue(result.getType().contains("intra"));

        verify(transactionRepository, times(2)).save(any(Transaction.class));
        verify(accountService, never()).ensureCentralBank();
    }

    @Test
    void transfer_ShouldTransferInterBankWithFee() {
        Account exp = createAccount(1L, "UBA", "actif", 500.0);
        Account dest = createAccount(2L, "ECO", "actif", 100.0);
        Account central = createAccount(0L, "CENTRAL", "actif", 1000.0);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(exp));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(dest));
        when(accountService.ensureCentralBank()).thenReturn(central);
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transaction result = transactionService.transfer(1L, 2L, 200.0);

        double fee = Math.round(200.0 * 0.01);
        assertEquals(500.0 - (200.0 + fee), exp.getSolde(), 0.001);
        assertEquals(100.0 + 200.0, dest.getSolde(), 0.001);
        assertEquals(1000.0 + fee, central.getSolde(), 0.001);
        assertTrue(result.getType().contains("inter"));
        assertEquals(fee, result.getFrais());

        verify(transactionRepository, times(3)).save(any(Transaction.class));
        verify(accountService, times(1)).ensureCentralBank();
    }

    // ── getTransactions ────────────────────────────────────────

    @Test
    void getTransactions_ShouldThrowWhenAccountNotFound() {
        when(accountRepository.existsById(1L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.getTransactions(1L));
    }

    @Test
    void getTransactions_ShouldReturnOrderedList() {
        when(accountRepository.existsById(1L)).thenReturn(true);
        List<Transaction> expected = List.of(new Transaction(), new Transaction());
        when(transactionRepository.findByAccountIdOrderByDateDesc(1L)).thenReturn(expected);

        List<Transaction> result = transactionService.getTransactions(1L);

        assertEquals(2, result.size());
    }
}
