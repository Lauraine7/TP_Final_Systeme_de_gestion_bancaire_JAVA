package com.example.banque.controller;

import com.example.banque.model.Account;
import com.example.banque.model.User;
import com.example.banque.repository.UserRepository;
import com.example.banque.security.JwtUserDetails;
import com.example.banque.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin")
public class AdminController {
    private final AccountService accountService;
    private final UserRepository userRepository;

    public AdminController(AccountService accountService, UserRepository userRepository) {
        this.accountService = accountService;
        this.userRepository = userRepository;
    }

    @GetMapping("/statistiques")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
    public ResponseEntity<?> getStats() {
        long totalComptes = accountService.getAccounts().size();
        long totalTransactions = accountService.getTotalTransactionsCount();
        double totalSolde = accountService.getTotalSolde();
        return ResponseEntity.ok(
                java.util.Map.of(
                        "totalComptes", totalComptes,
                        "totalTransactions", totalTransactions,
                        "soldeTotal", totalSolde
                )
        );
    }

    @GetMapping("/comptes")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
    public ResponseEntity<List<Account>> listAccounts(@RequestParam(required = false) String type) {
        if (type == null) {
            return ResponseEntity.ok(accountService.getAccounts());
        }
        String upperType = type.toUpperCase();
        if ("USER".equals(upperType)) {
            List<Account> users = userRepository.findAll().stream()
                    .filter(u -> "USER".equalsIgnoreCase(u.getRole()) && u.getAccount() != null)
                    .map(User::getAccount)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(users);
        } else if ("ADMIN".equals(upperType)) {
            List<Account> admins = userRepository.findAll().stream()
                    .filter(u -> List.of("ADMIN", "SUPERADMIN").contains(u.getRole().toUpperCase()) && u.getAccount() != null)
                    .map(User::getAccount)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(admins);
        }
        return ResponseEntity.ok(accountService.getAccounts());
    }

    @DeleteMapping("/comptes/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
    public ResponseEntity<Account> deleteAccount(@PathVariable Long id, @AuthenticationPrincipal JwtUserDetails user) {
        Account target = accountService.getAccount(id);
        if (target == null) {
            return ResponseEntity.notFound().build();
        }
        if ("ADMIN".equalsIgnoreCase(user.getRole()) && target.getUser() != null
                && List.of("ADMIN", "SUPERADMIN").contains(target.getUser().getRole().toUpperCase())) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(accountService.deleteAccount(id));
    }
}
