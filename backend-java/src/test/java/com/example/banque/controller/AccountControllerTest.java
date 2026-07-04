package com.example.banque.controller;

import com.example.banque.model.Account;
import com.example.banque.model.User;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountControllerTest {

    @Mock
    private AccountService accountService;

    @InjectMocks
    private AccountController controller;

    private final JwtUserDetails user = new JwtUserDetails(1L, "user@test.com", "USER", 10L);
    private final JwtUserDetails admin = new JwtUserDetails(2L, "admin@test.com", "ADMIN", null);
    private final JwtUserDetails otherUser = new JwtUserDetails(3L, "other@test.com", "USER", 99L);

    @Test
    void home_ShouldReturnOk() {
        ResponseEntity<String> resp = controller.home();
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("API Système de transaction bancaire Java active.", resp.getBody());
    }

    @Test
    void createAccount_ShouldReturn201() {
        Account account = new Account("Jean", "Dupont", "j@d.com", "courant", "UBA");
        account.setId(1L);
        when(accountService.createAccount(eq("Jean"), eq("Dupont"), eq("j@d.com"), eq("courant"), eq("UBA"), isNull()))
                .thenReturn(account);

        ResponseEntity<Account> resp = controller.createAccount(Map.of(
                "nom", "Jean", "prenom", "Dupont", "email", "j@d.com",
                "typeCompte", "courant", "codeBanque", "UBA"));

        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        assertEquals("Jean", resp.getBody().getNom());
    }

    @Test
    void createAccount_ShouldHandleUserId() {
        when(accountService.createAccount(anyString(), anyString(), anyString(), anyString(), anyString(), eq(1L)))
                .thenReturn(new Account());

        controller.createAccount(Map.of(
                "nom", "N", "prenom", "P", "email", "e@m.com",
                "userId", 1));
    }

    @Test
    void listAccounts_ShouldReturn200() {
        when(accountService.getAccounts()).thenReturn(List.of(new Account(), new Account()));
        ResponseEntity<List<Account>> resp = controller.listAccounts();
        assertEquals(2, resp.getBody().size());
    }

    @Test
    void getAccount_AsOwner_ShouldReturnAccount() {
        Account account = new Account("Alice", "M", "a@m.com", "courant", "UBA");
        account.setId(10L);
        when(accountService.getAccount(10L)).thenReturn(account);

        ResponseEntity<Account> resp = controller.getAccount(10L, user);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("Alice", resp.getBody().getNom());
    }

    @Test
    void getAccount_NotOwner_ShouldThrowSecurityException() {
        assertThrows(SecurityException.class, () -> controller.getAccount(10L, otherUser));
    }

    @Test
    void getAccount_AsAdmin_ShouldReturnAccount() {
        Account account = new Account("Admin", "View", "a@v.com", "courant", "UBA");
        account.setId(10L);
        when(accountService.getAccount(10L)).thenReturn(account);

        ResponseEntity<Account> resp = controller.getAccount(10L, admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void getAccount_NotFound_ShouldReturn404() {
        when(accountService.getAccount(10L)).thenReturn(null);
        ResponseEntity<Account> resp = controller.getAccount(10L, user);
        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
    }

    @Test
    void getBalance_ShouldReturnSolde() {
        Account account = new Account("Alice", "M", "a@m.com", "courant", "UBA");
        account.setId(10L);
        account.setSolde(500.0);
        when(accountService.getAccount(10L)).thenReturn(account);

        ResponseEntity<Map<String, Object>> resp = controller.getBalance(10L, user);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals(500.0, resp.getBody().get("solde"));
    }

    @Test
    void getBalance_NotFound_ShouldReturn404() {
        when(accountService.getAccount(10L)).thenReturn(null);
        ResponseEntity<Map<String, Object>> resp = controller.getBalance(10L, user);
        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
    }

    @Test
    void deleteAccount_ShouldReturn200() {
        Account account = new Account();
        when(accountService.deleteAccount(1L)).thenReturn(account);
        assertEquals(HttpStatus.OK, controller.deleteAccount(1L).getStatusCode());
    }

    @Test
    void patchAccount_ShouldReturn200() {
        Account account = new Account("Old", "O", "o@o.com", "courant", "UBA");
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(accountService.updateAccount(eq(1L), anyMap())).thenReturn(account);

        ResponseEntity<Account> resp = controller.patchAccount(1L, Map.of("nom", "New"), admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("Old", resp.getBody().getNom());
    }

    @Test
    void patchAccount_NotFound_ShouldReturn404() {
        when(accountService.getAccount(99L)).thenReturn(null);
        ResponseEntity<Account> resp = controller.patchAccount(99L, Map.of(), admin);
        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
    }

    @Test
    void patchAccount_AdminCannotPatchAdminOrSuperadmin_ShouldReturn403() {
        Account target = new Account("Admin", "Target", "at@t.com", "service", "CENTRAL");
        target.setId(2L);
        User targetUser = new User("at@t.com", "pass", "ADMIN");
        target.setUser(targetUser);
        when(accountService.getAccount(2L)).thenReturn(target);

        ResponseEntity<Account> resp = controller.patchAccount(2L, Map.of(), admin);
        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
    }

    @Test
    void patchAccount_SuperadminCanPatchAdmin() {
        Account target = new Account("Admin", "Target", "at@t.com", "service", "CENTRAL");
        target.setId(2L);
        User targetUser = new User("at@t.com", "pass", "ADMIN");
        target.setUser(targetUser);
        JwtUserDetails superadmin = new JwtUserDetails(3L, "super@test.com", "SUPERADMIN", null);
        when(accountService.getAccount(2L)).thenReturn(target);
        when(accountService.updateAccount(eq(2L), anyMap())).thenReturn(target);

        ResponseEntity<Account> resp = controller.patchAccount(2L, Map.of("nom", "New"), superadmin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void getAccount_WithNullUser_ShouldThrow() {
        assertThrows(SecurityException.class,
                () -> controller.getAccount(10L, null));
    }

    @Test
    void getAccount_WithNullAccountId_ShouldThrow() {
        JwtUserDetails noAccUser = new JwtUserDetails(4L, "noacc@test.com", "USER", null);
        assertThrows(SecurityException.class,
                () -> controller.getAccount(10L, noAccUser));
    }

    @Test
    void getBalance_WithNullUser_ShouldThrow() {
        assertThrows(SecurityException.class,
                () -> controller.getBalance(10L, null));
    }

    @Test
    void getBalance_WithNullAccountId_ShouldThrow() {
        JwtUserDetails noAccUser = new JwtUserDetails(4L, "noacc@test.com", "USER", null);
        assertThrows(SecurityException.class,
                () -> controller.getBalance(10L, noAccUser));
    }

    @Test
    void patchAccount_AdminCanPatchUserAccount() {
        Account target = new Account("User", "One", "uo@u.com", "courant", "UBA");
        target.setId(3L);
        User targetUser = new User("uo@u.com", "pass", "USER");
        target.setUser(targetUser);
        when(accountService.getAccount(3L)).thenReturn(target);
        when(accountService.updateAccount(eq(3L), anyMap())).thenReturn(target);

        ResponseEntity<Account> resp = controller.patchAccount(3L, Map.of("nom", "New"), admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }
}
