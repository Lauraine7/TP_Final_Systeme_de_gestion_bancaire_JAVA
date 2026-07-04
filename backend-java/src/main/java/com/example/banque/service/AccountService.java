package com.example.banque.service;

import com.example.banque.model.Account;
import com.example.banque.model.Transaction;
import com.example.banque.model.User;
import com.example.banque.repository.AccountRepository;
import com.example.banque.repository.TransactionRepository;
import com.example.banque.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AccountService {
    private static final List<String> SUPPORTED_BANKS = List.of("UBA", "ECO", "AFB", "BIC", "CENTRAL");
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public AccountService(AccountRepository accountRepository,
                          TransactionRepository transactionRepository,
                          UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Account ensureCentralBank() {
        return accountRepository.findByEmail("banque@system.com").orElseGet(() -> {
            Account central = new Account("BANQUE", "CENTRALE", "banque@system.com", "service", "CENTRAL");
            central.setSolde(0.0);
            central.setStatut("actif");
            return accountRepository.save(central);
        });
    }

    public Account createAccount(String nom, String prenom, String email, String typeCompte, String codeBanque, Long userId) {
        if (codeBanque == null || codeBanque.isBlank()) {
            codeBanque = "UBA";
        }
        if (!SUPPORTED_BANKS.contains(codeBanque)) {
            throw new IllegalArgumentException("Banque non supportée. Banques valides : " + String.join(", ", SUPPORTED_BANKS));
        }
        if (typeCompte == null || typeCompte.isBlank()) {
            typeCompte = "courant";
        }
        if (!List.of("courant", "epargne", "service").contains(typeCompte)) {
            throw new IllegalArgumentException("Type de compte invalide (doit être courant ou epargne)");
        }
        if (accountRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Un compte avec cet email existe déjà");
        }

        Account account = new Account(nom, prenom, email, typeCompte, codeBanque);
        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));
            account.setUser(user);
            user.setAccount(account);
        }
        return accountRepository.save(account);
    }

    public List<Account> getAccounts() {
        ensureCentralBank();
        return accountRepository.findAll();
    }

    public Account getAccount(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    @Transactional
    public Account deleteAccount(Long id) {
        if (id == 0L) {
            throw new IllegalArgumentException("Impossible de supprimer le compte BANQUE CENTRALE");
        }
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable"));
        transactionRepository.deleteAll(account.getTransactions());
        accountRepository.delete(account);
        return account;
    }

    @Transactional
    public Account changeStatus(Long id, String nouveauStatut) {
        if (!List.of("actif", "suspendu", "fermé").contains(nouveauStatut)) {
            throw new IllegalArgumentException("Statut invalide (doit être actif, suspendu ou fermé)");
        }
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable"));
        account.setStatut(nouveauStatut);
        return accountRepository.save(account);
    }

    @Transactional
    public Account updateAccount(Long id, Map<String, Object> updates) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable"));
        if (updates.containsKey("nom")) {
            account.setNom((String) updates.get("nom"));
        }
        if (updates.containsKey("prenom")) {
            account.setPrenom((String) updates.get("prenom"));
        }
        if (updates.containsKey("email")) {
            account.setEmail((String) updates.get("email"));
        }
        if (updates.containsKey("typeCompte")) {
            account.setTypeCompte((String) updates.get("typeCompte"));
        }
        if (updates.containsKey("codeBanque")) {
            account.setCodeBanque((String) updates.get("codeBanque"));
        }
        if (updates.containsKey("statut")) {
            account.setStatut((String) updates.get("statut"));
        }
        return accountRepository.save(account);
    }

    public long getTotalTransactionsCount() {
        return transactionRepository.count();
    }

    public double getTotalSolde() {
        return accountRepository.findAll().stream().mapToDouble(a -> a.getSolde() == null ? 0.0 : a.getSolde()).sum();
    }
}
