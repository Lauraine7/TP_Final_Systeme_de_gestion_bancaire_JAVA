package com.example.banque.controller;

import com.example.banque.model.Account;
import com.example.banque.security.JwtUserDetails;
import com.example.banque.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class AccountController {
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/")
    public ResponseEntity<String> home() {
        return ResponseEntity.ok("API Système de transaction bancaire Java active.");
    }

    @PostMapping("/admin/comptes")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
    public ResponseEntity<Account> createAccount(@RequestBody Map<String, Object> body) {
        String nom = (String) body.get("nom");
        String prenom = (String) body.get("prenom");
        String email = (String) body.get("email");
        String typeCompte = (String) body.getOrDefault("typeCompte", "courant");
        String codeBanque = (String) body.getOrDefault("codeBanque", "UBA");
        Long userId = body.containsKey("userId") ? ((Number) body.get("userId")).longValue() : null;
        return ResponseEntity.status(201).body(accountService.createAccount(nom, prenom, email, typeCompte, codeBanque, userId));
    }

    @GetMapping("/comptes")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
    public ResponseEntity<List<Account>> listAccounts() {
        return ResponseEntity.ok(accountService.getAccounts());
    }

    @GetMapping("/comptes/{id}")
    public ResponseEntity<Account> getAccount(@PathVariable Long id, @AuthenticationPrincipal JwtUserDetails user) {
        assertOwnerOrAdmin(user, id);
        Account account = accountService.getAccount(id);
        if (account == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(account);
    }

    @GetMapping("/comptes/{id}/solde")
    public ResponseEntity<Map<String, Object>> getBalance(@PathVariable Long id, @AuthenticationPrincipal JwtUserDetails user) {
        assertOwnerOrAdmin(user, id);
        Account account = accountService.getAccount(id);
        if (account == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("compte", account.getNom() + " " + account.getPrenom(), "solde", account.getSolde()));
    }

    @DeleteMapping("/comptes/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
    public ResponseEntity<Account> deleteAccount(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.deleteAccount(id));
    }

    @PatchMapping("/admin/comptes/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
    public ResponseEntity<Account> patchAccount(@PathVariable Long id,
                                                @RequestBody Map<String, Object> updates,
                                                @AuthenticationPrincipal JwtUserDetails user) {
        Account target = accountService.getAccount(id);
        if (target == null) {
            return ResponseEntity.notFound().build();
        }
        if ("ADMIN".equalsIgnoreCase(user.getRole()) && target.getUser() != null
                && List.of("ADMIN", "SUPERADMIN").contains(target.getUser().getRole().toUpperCase())) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(accountService.updateAccount(id, updates));
    }

    private void assertOwnerOrAdmin(JwtUserDetails user, Long accountId) {
        boolean isAdmin = user != null && List.of("ADMIN", "SUPERADMIN").contains(user.getRole().toUpperCase());
        if (!isAdmin && (user == null || user.getAccountId() == null || !user.getAccountId().equals(accountId))) {
            throw new SecurityException("Accès refusé : vous devez être le propriétaire du compte ou administrateur");
        }
    }
}
