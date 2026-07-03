package com.example.banque.controller;

import com.example.banque.dto.AmountRequest;
import com.example.banque.dto.MessageResponse;
import com.example.banque.dto.TransferRequest;
import com.example.banque.model.Transaction;
import com.example.banque.security.JwtUserDetails;
import com.example.banque.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class TransactionController {
    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/comptes/{id}/depot")
    public ResponseEntity<?> deposit(@PathVariable Long id,
                                     @RequestBody AmountRequest request,
                                     @AuthenticationPrincipal JwtUserDetails user) {
        assertOwnerOrAdmin(user, id);
        Transaction transaction = transactionService.deposit(id, request.getMontant());
        return ResponseEntity.ok(Map.of(
                "message", "Dépôt effectué avec succès !",
                "transaction", transaction,
                "saldo", transaction.getSoldeApres()));
    }

    @PostMapping("/comptes/{id}/retrait")
    public ResponseEntity<?> withdraw(@PathVariable Long id,
                                      @RequestBody AmountRequest request,
                                      @AuthenticationPrincipal JwtUserDetails user) {
        assertOwnerOrAdmin(user, id);
        Transaction transaction = transactionService.withdraw(id, request.getMontant());
        return ResponseEntity.ok(Map.of(
                "message", "Retrait effectué avec succès !",
                "transaction", transaction,
                "frais", transaction.getFrais(),
                "soldeApres", transaction.getSoldeApres()));
    }

    @PostMapping("/transfert")
    public ResponseEntity<?> transfer(@RequestBody TransferRequest request,
                                      @AuthenticationPrincipal JwtUserDetails user) {
        boolean isAdmin = user != null && List.of("ADMIN", "SUPERADMIN").contains(user.getRole().toUpperCase());
        if (!isAdmin && (user == null || !user.getAccountId().equals(request.getExpediteurId()))) {
            return ResponseEntity.status(403).body(new MessageResponse("Vous ne pouvez effectuer un transfert que depuis votre propre compte"));
        }
        Transaction transaction = transactionService.transfer(request.getExpediteurId(), request.getDestinataireId(), request.getMontant());
        return ResponseEntity.ok(Map.of(
                "message", "Transfert effectué avec succès",
                "transaction", transaction));
    }

    @GetMapping("/comptes/{id}/transactions")
    public ResponseEntity<?> getTransactions(@PathVariable Long id,
                                             @AuthenticationPrincipal JwtUserDetails user) {
        assertOwnerOrAdmin(user, id);
        List<Transaction> transactions = transactionService.getTransactions(id);
        return ResponseEntity.ok(Map.of("total", transactions.size(), "transactions", transactions));
    }

    private void assertOwnerOrAdmin(JwtUserDetails user, Long accountId) {
        boolean isAdmin = user != null && List.of("ADMIN", "SUPERADMIN").contains(user.getRole().toUpperCase());
        if (!isAdmin && (user == null || user.getAccountId() == null || !user.getAccountId().equals(accountId))) {
            throw new SecurityException("Accès refusé : vous devez être le propriétaire du compte ou administrateur");
        }
    }
}
