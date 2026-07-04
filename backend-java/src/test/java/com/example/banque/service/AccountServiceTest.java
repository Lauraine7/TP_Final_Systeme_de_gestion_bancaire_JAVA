package com.example.banque.service;

import com.example.banque.model.Account;
import com.example.banque.model.Transaction;
import com.example.banque.model.User;
import com.example.banque.repository.AccountRepository;
import com.example.banque.repository.TransactionRepository;
import com.example.banque.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccountService accountService;

    // ── ensureCentralBank ──────────────────────────────────────

    @Test
    void ensureCentralBank_ShouldCreateWhenNotExists() {
        when(accountRepository.findByEmail("banque@system.com")).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.ensureCentralBank();

        assertNotNull(result);
        assertEquals("BANQUE", result.getNom());
        assertEquals("CENTRALE", result.getPrenom());
        assertEquals("banque@system.com", result.getEmail());
        assertEquals("service", result.getTypeCompte());
        assertEquals(0.0, result.getSolde());
        assertEquals("actif", result.getStatut());
    }

    @Test
    void ensureCentralBank_ShouldReturnExistingWhenPresent() {
        Account existing = new Account("BANQUE", "CENTRALE", "banque@system.com", "service", "CENTRAL");
        existing.setId(0L);
        when(accountRepository.findByEmail("banque@system.com")).thenReturn(Optional.of(existing));

        Account result = accountService.ensureCentralBank();

        assertSame(existing, result);
        verify(accountRepository, never()).save(any());
    }

    // ── createAccount ──────────────────────────────────────────

    @Test
    void createAccount_ShouldThrowWhenBankUnsupported() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", "XYZ", null));
        assertTrue(ex.getMessage().contains("Banque non supportée"));
    }

    @Test
    void createAccount_ShouldUseDefaultBankWhenBlank() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", "", null);

        assertEquals("UBA", result.getCodeBanque());
    }

    @Test
    void createAccount_ShouldUseDefaultTypeWhenBlank() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.createAccount("Jean", "Dupont", "jean@example.com", "", "UBA", null);

        assertEquals("courant", result.getTypeCompte());
    }

    @Test
    void createAccount_ShouldUseDefaultBankWhenNull() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", null, null);

        assertEquals("UBA", result.getCodeBanque());
    }

    @Test
    void createAccount_ShouldUseDefaultTypeWhenNull() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.createAccount("Jean", "Dupont", "jean@example.com", null, "UBA", null);

        assertEquals("courant", result.getTypeCompte());
    }

    @Test
    void createAccount_ShouldThrowWhenInvalidType() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Jean", "Dupont", "jean@example.com", "invalid", "UBA", null));
        assertTrue(ex.getMessage().contains("Type de compte invalide"));
    }

    @Test
    void createAccount_ShouldThrowWhenEmailExists() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.of(new Account()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", "UBA", null));
        assertTrue(ex.getMessage().contains("existe déjà"));
    }

    @Test
    void createAccount_ShouldSaveAndReturnAccount() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.createAccount("Jean", "Dupont", "jean@example.com", "epargne", "ECO", null);

        assertNotNull(result);
        assertEquals("Jean", result.getNom());
        assertEquals("Dupont", result.getPrenom());
        assertEquals("jean@example.com", result.getEmail());
        assertEquals("epargne", result.getTypeCompte());
        assertEquals("ECO", result.getCodeBanque());
        assertEquals(0.0, result.getSolde());
        assertEquals("actif", result.getStatut());
    }

    @Test
    void createAccount_ShouldLinkUserWhenUserIdProvided() {
        User user = new User("test@test.com", "pass", "USER");
        user.setId(1L);

        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", "UBA", 1L);

        assertSame(user, result.getUser());
        assertSame(result, user.getAccount());
    }

    @Test
    void createAccount_ShouldThrowWhenUserNotFound() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", "UBA", 99L));
        assertTrue(ex.getMessage().contains("Utilisateur introuvable"));
    }

    // ── getAccounts ────────────────────────────────────────────

    @Test
    void getAccounts_ShouldEnsureCentralBankAndReturnAll() {
        when(accountRepository.findByEmail("banque@system.com")).thenReturn(Optional.of(new Account()));
        List<Account> expected = List.of(new Account(), new Account());
        when(accountRepository.findAll()).thenReturn(expected);

        List<Account> result = accountService.getAccounts();

        assertEquals(2, result.size());
    }

    // ── getAccount ─────────────────────────────────────────────

    @Test
    void getAccount_ShouldReturnAccountWhenFound() {
        Account account = new Account();
        account.setId(1L);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        Account result = accountService.getAccount(1L);

        assertSame(account, result);
    }

    @Test
    void getAccount_ShouldReturnNullWhenNotFound() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        assertNull(accountService.getAccount(99L));
    }

    // ── deleteAccount ──────────────────────────────────────────

    @Test
    void deleteAccount_ShouldThrowWhenCentralBank() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.deleteAccount(0L));
        assertTrue(ex.getMessage().contains("BANQUE CENTRALE"));
    }

    @Test
    void deleteAccount_ShouldThrowWhenNotFound() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.deleteAccount(99L));
        assertTrue(ex.getMessage().contains("introuvable"));
    }

    @Test
    void deleteAccount_ShouldDeleteTransactionsAndAccount() {
        Account account = new Account();
        account.setId(1L);
        Transaction t1 = new Transaction();
        Transaction t2 = new Transaction();
        account.getTransactions().add(t1);
        account.getTransactions().add(t2);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        doNothing().when(transactionRepository).deleteAll(anyList());

        Account result = accountService.deleteAccount(1L);

        assertSame(account, result);
        verify(transactionRepository).deleteAll(Arrays.asList(t1, t2));
        verify(accountRepository).delete(account);
    }

    // ── changeStatus ───────────────────────────────────────────

    @Test
    void changeStatus_ShouldThrowWhenInvalidStatus() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.changeStatus(1L, "bogus"));
        assertTrue(ex.getMessage().contains("Statut invalide"));
    }

    @Test
    void changeStatus_ShouldThrowWhenAccountNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.changeStatus(1L, "suspendu"));
        assertTrue(ex.getMessage().contains("introuvable"));
    }

    @Test
    void changeStatus_ShouldUpdateAndSave() {
        Account account = new Account();
        account.setId(1L);
        account.setStatut("actif");

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);

        Account result = accountService.changeStatus(1L, "fermé");

        assertEquals("fermé", result.getStatut());
    }

    // ── updateAccount ──────────────────────────────────────────

    @Test
    void updateAccount_ShouldThrowWhenNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> accountService.updateAccount(1L, Map.of("nom", "Nouveau")));
        assertTrue(ex.getMessage().contains("introuvable"));
    }

    @Test
    void updateAccount_ShouldHandlePartialUpdates() {
        Account account = new Account("Old", "Old", "old@mail.com", "courant", "UBA");
        account.setId(1L);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);

        Map<String, Object> updates = new HashMap<>();
        updates.put("email", "new@mail.com");

        Account result = accountService.updateAccount(1L, updates);

        assertEquals("Old", result.getNom());
        assertEquals("new@mail.com", result.getEmail());
        assertEquals("courant", result.getTypeCompte());
    }

    @Test
    void updateAccount_ShouldUpdateProvidedFields() {
        Account account = new Account("Old", "Old", "old@mail.com", "courant", "UBA");
        account.setId(1L);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);

        Map<String, Object> updates = new HashMap<>();
        updates.put("nom", "NewName");
        updates.put("prenom", "NewPrenom");
        updates.put("email", "new@mail.com");
        updates.put("typeCompte", "epargne");
        updates.put("codeBanque", "BIC");
        updates.put("statut", "suspendu");

        Account result = accountService.updateAccount(1L, updates);

        assertEquals("NewName", result.getNom());
        assertEquals("NewPrenom", result.getPrenom());
        assertEquals("new@mail.com", result.getEmail());
        assertEquals("epargne", result.getTypeCompte());
        assertEquals("BIC", result.getCodeBanque());
        assertEquals("suspendu", result.getStatut());
    }

    // ── Statistics ─────────────────────────────────────────────

    @Test
    void getTotalTransactionsCount_ShouldReturnCount() {
        when(transactionRepository.count()).thenReturn(42L);
        assertEquals(42L, accountService.getTotalTransactionsCount());
    }

    @Test
    void getTotalSolde_ShouldSumAllBalances() {
        Account a1 = new Account(); a1.setSolde(100.0);
        Account a2 = new Account(); a2.setSolde(200.0);
        when(accountRepository.findAll()).thenReturn(Arrays.asList(a1, a2));

        assertEquals(300.0, accountService.getTotalSolde(), 0.001);
    }

    @Test
    void getTotalSolde_ShouldHandleNullBalances() {
        Account a1 = new Account(); a1.setSolde(null);
        Account a2 = new Account(); a2.setSolde(50.0);
        when(accountRepository.findAll()).thenReturn(Arrays.asList(a1, a2));

        assertEquals(50.0, accountService.getTotalSolde(), 0.001);
    }
}
