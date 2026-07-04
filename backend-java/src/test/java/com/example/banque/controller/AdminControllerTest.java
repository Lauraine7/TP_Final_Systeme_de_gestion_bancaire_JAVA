package com.example.banque.controller;

import com.example.banque.model.Account;
import com.example.banque.model.User;
import com.example.banque.repository.UserRepository;
import com.example.banque.security.JwtUserDetails;
import com.example.banque.service.AccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private AccountService accountService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminController controller;

    private final JwtUserDetails admin = new JwtUserDetails(1L, "admin@test.com", "ADMIN", null);
    private final JwtUserDetails superadmin = new JwtUserDetails(2L, "super@test.com", "SUPERADMIN", null);

    @Test
    void getStats_ShouldReturn200() {
        when(accountService.getAccounts()).thenReturn(List.of(new Account(), new Account()));
        when(accountService.getTotalTransactionsCount()).thenReturn(10L);
        when(accountService.getTotalSolde()).thenReturn(5000.0);

        ResponseEntity<?> resp = controller.getStats();
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        var body = (java.util.Map<String, Object>) resp.getBody();
        assertEquals(2L, body.get("totalComptes"));
        assertEquals(10L, body.get("totalTransactions"));
        assertEquals(5000.0, (double) body.get("soldeTotal"), 0.001);
    }

    @Test
    void listAccounts_NoType_ShouldReturnAll() {
        when(accountService.getAccounts()).thenReturn(List.of(new Account(), new Account()));
        ResponseEntity<List<Account>> resp = controller.listAccounts(null);
        assertEquals(2, resp.getBody().size());
    }

    @Test
    void listAccounts_TypeUser_ShouldReturnUserAccounts() {
        User u1 = new User("u1@t.com", "pass", "USER");
        Account a1 = new Account("U1", "U1", "u1@t.com", "courant", "UBA");
        u1.setAccount(a1);
        when(userRepository.findAll()).thenReturn(List.of(u1));

        ResponseEntity<List<Account>> resp = controller.listAccounts("USER");
        assertEquals(1, resp.getBody().size());
    }

    @Test
    void listAccounts_TypeUser_SkipsNullAccount() {
        User u1 = new User("u1@t.com", "pass", "USER");
        when(userRepository.findAll()).thenReturn(List.of(u1));

        ResponseEntity<List<Account>> resp = controller.listAccounts("USER");
        assertEquals(0, resp.getBody().size());
    }

    @Test
    void listAccounts_TypeAdmin_ShouldReturnAdminAccounts() {
        User u1 = new User("a1@t.com", "pass", "ADMIN");
        Account a1 = new Account("A1", "A1", "a1@t.com", "service", "CENTRAL");
        u1.setAccount(a1);
        when(userRepository.findAll()).thenReturn(List.of(u1));

        ResponseEntity<List<Account>> resp = controller.listAccounts("ADMIN");
        assertEquals(1, resp.getBody().size());
    }

    @Test
    void listAccounts_TypeAdmin_SkipsNullAccount() {
        User u1 = new User("a1@t.com", "pass", "ADMIN");
        when(userRepository.findAll()).thenReturn(List.of(u1));

        ResponseEntity<List<Account>> resp = controller.listAccounts("ADMIN");
        assertEquals(0, resp.getBody().size());
    }

    @Test
    void listAccounts_UnknownType_ShouldReturnAll() {
        when(accountService.getAccounts()).thenReturn(List.of(new Account()));
        ResponseEntity<List<Account>> resp = controller.listAccounts("UNKNOWN");
        assertEquals(1, resp.getBody().size());
    }

    @Test
    void deleteAccount_ShouldReturn200() {
        Account account = new Account("User", "U", "u@u.com", "courant", "UBA");
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(accountService.deleteAccount(1L)).thenReturn(account);

        ResponseEntity<Account> resp = controller.deleteAccount(1L, superadmin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void deleteAccount_NotFound_ShouldReturn404() {
        when(accountService.getAccount(99L)).thenReturn(null);
        ResponseEntity<Account> resp = controller.deleteAccount(99L, superadmin);
        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
    }

    @Test
    void deleteAccount_AdminCannotDeleteAdmin_ShouldReturn403() {
        Account target = new Account("Admin", "T", "at@t.com", "service", "CENTRAL");
        target.setId(2L);
        target.setUser(new User("at@t.com", "pass", "ADMIN"));
        when(accountService.getAccount(2L)).thenReturn(target);

        ResponseEntity<Account> resp = controller.deleteAccount(2L, admin);
        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
    }

    @Test
    void deleteAccount_SuperadminCanDeleteAdmin() {
        Account target = new Account("Admin", "T", "at@t.com", "service", "CENTRAL");
        target.setId(2L);
        target.setUser(new User("at@t.com", "pass", "ADMIN"));
        when(accountService.getAccount(2L)).thenReturn(target);
        when(accountService.deleteAccount(2L)).thenReturn(target);

        ResponseEntity<Account> resp = controller.deleteAccount(2L, superadmin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void deleteAccount_AdminCanDeleteUserAccount() {
        Account target = new Account("User", "U", "uu@u.com", "courant", "UBA");
        target.setId(3L);
        target.setUser(new User("uu@u.com", "pass", "USER"));
        when(accountService.getAccount(3L)).thenReturn(target);
        when(accountService.deleteAccount(3L)).thenReturn(target);

        ResponseEntity<Account> resp = controller.deleteAccount(3L, admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void deleteAccount_AdminCanDeleteAccountWithNoUser() {
        Account target = new Account("NoUser", "N", "nu@n.com", "courant", "UBA");
        target.setId(4L);
        when(accountService.getAccount(4L)).thenReturn(target);
        when(accountService.deleteAccount(4L)).thenReturn(target);

        ResponseEntity<Account> resp = controller.deleteAccount(4L, admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void listAccounts_TypeUser_WithMixedRoles() {
        User u1 = new User("u1@t.com", "pass", "USER");
        Account a1 = new Account("U1", "U1", "u1@t.com", "courant", "UBA");
        u1.setAccount(a1);
        User u2 = new User("a1@t.com", "pass", "ADMIN");
        Account a2 = new Account("A1", "A1", "a1@t.com", "courant", "UBA");
        u2.setAccount(a2);
        when(userRepository.findAll()).thenReturn(List.of(u1, u2));

        ResponseEntity<List<Account>> resp = controller.listAccounts("USER");
        assertEquals(1, resp.getBody().size());
        assertEquals("U1", resp.getBody().get(0).getNom());
    }

    @Test
    void listAccounts_TypeAdmin_WithMixedRoles() {
        User u1 = new User("u1@t.com", "pass", "USER");
        Account a1 = new Account("U1", "U1", "u1@t.com", "courant", "UBA");
        u1.setAccount(a1);
        User u2 = new User("a1@t.com", "pass", "ADMIN");
        Account a2 = new Account("A1", "A1", "a1@t.com", "courant", "UBA");
        u2.setAccount(a2);
        when(userRepository.findAll()).thenReturn(List.of(u1, u2));

        ResponseEntity<List<Account>> resp = controller.listAccounts("ADMIN");
        assertEquals(1, resp.getBody().size());
        assertEquals("A1", resp.getBody().get(0).getNom());
    }
}
