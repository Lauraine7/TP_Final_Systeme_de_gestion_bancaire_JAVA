package com.example.banque.service;

import com.example.banque.model.Account;
import com.example.banque.model.Transaction;
import com.example.banque.repository.AccountRepository;
import com.example.banque.repository.TransactionRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionService {
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AccountService accountService;

    public TransactionService(AccountRepository accountRepository,
                              TransactionRepository transactionRepository,
                              AccountService accountService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.accountService = accountService;
    }

    @Transactional
    public Transaction deposit(Long accountId, Double montant) {
        if (montant == null || montant <= 0) {
            throw new IllegalArgumentException("Le montant doit être supérieur à 0");
        }
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable"));
        if (!"actif".equalsIgnoreCase(account.getStatut())) {
            throw new IllegalArgumentException("Opération impossible : le compte est " + account.getStatut());
        }
        account.setSolde(account.getSolde() + montant);
        accountRepository.save(account);

        Transaction transaction = new Transaction("depot", montant, 0.0, account.getSolde());
        transaction.setAccount(account);
        return transactionRepository.save(transaction);
    }

    @Transactional
    public Transaction withdraw(Long accountId, Double montant) {
        if (montant == null || montant <= 0) {
            throw new IllegalArgumentException("Le montant doit être supérieur à 0");
        }
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable"));
        Account central = accountService.ensureCentralBank();
        if (!"actif".equalsIgnoreCase(account.getStatut())) {
            throw new IllegalArgumentException("Opération impossible : le compte est " + account.getStatut());
        }
        double frais = Math.round(montant * 0.01);
        double total = montant + frais;
        if (account.getSolde() < total) {
            throw new IllegalArgumentException("Solde insuffisant (Nécessaire: " + total + " FCFA, Solde: " + account.getSolde() + " FCFA)");
        }
        account.setSolde(account.getSolde() - total);
        accountRepository.save(account);

        Transaction retrait = new Transaction("retrait", montant, frais, account.getSolde());
        retrait.setAccount(account);
        transactionRepository.save(retrait);

        central.setSolde(central.getSolde() + frais);
        accountRepository.save(central);
        Transaction commission = new Transaction("commission_retrait", frais, frais, central.getSolde());
        commission.setAccount(central);
        commission.setExpediteurId(account.getId());
        return transactionRepository.save(commission);
    }

    @Transactional
    public Transaction transfer(Long expediteurId, Long destinataireId, Double montant) {
        if (expediteurId == null || destinataireId == null || montant == null || montant <= 0) {
            throw new IllegalArgumentException("expediteurId, destinataireId et montant (>0) sont obligatoires");
        }
        if (expediteurId.equals(destinataireId)) {
            throw new IllegalArgumentException("Expéditeur et destinataire doivent être différents");
        }
        Account expediteur = accountRepository.findById(expediteurId)
                .orElseThrow(() -> new IllegalArgumentException("Compte expéditeur introuvable"));
        Account destinataire = accountRepository.findById(destinataireId)
                .orElseThrow(() -> new IllegalArgumentException("Compte destinataire introuvable"));
        if (!"actif".equalsIgnoreCase(expediteur.getStatut())) {
            throw new IllegalArgumentException("Transfert impossible : le compte expéditeur est " + expediteur.getStatut());
        }
        if (!"actif".equalsIgnoreCase(destinataire.getStatut())) {
            throw new IllegalArgumentException("Transfert impossible : le compte destinataire est " + destinataire.getStatut());
        }

        boolean interBanque = !expediteur.getCodeBanque().equalsIgnoreCase(destinataire.getCodeBanque());
        double frais = interBanque ? Math.round(montant * 0.01) : 0.0;
        double total = montant + frais;
        if (expediteur.getSolde() < total) {
            String fraisText = interBanque ? " (incluant " + frais + " FCFA de frais inter-banque)" : "";
            throw new IllegalArgumentException("Solde insuffisant pour couvrir le transfert" + fraisText + ". Total nécessaire: " + total + " FCFA");
        }

        expediteur.setSolde(expediteur.getSolde() - total);
        accountRepository.save(expediteur);
        destinataire.setSolde(destinataire.getSolde() + montant);
        accountRepository.save(destinataire);

        String typeExpediteur = interBanque ? "transfert_inter_envoye" : "transfert_intra_envoye";
        Transaction sent = new Transaction(typeExpediteur, montant, frais, expediteur.getSolde());
        sent.setAccount(expediteur);
        sent.setDestinataireId(destinataire.getId());
        sent.setBanqueTiers(destinataire.getCodeBanque());
        transactionRepository.save(sent);

        String typeDestinataire = interBanque ? "transfert_inter_recu" : "transfert_intra_recu";
        Transaction received = new Transaction(typeDestinataire, montant, 0.0, destinataire.getSolde());
        received.setAccount(destinataire);
        received.setExpediteurId(expediteur.getId());
        received.setBanqueTiers(expediteur.getCodeBanque());
        transactionRepository.save(received);

        if (frais > 0) {
            Account central = accountService.ensureCentralBank();
            central.setSolde(central.getSolde() + frais);
            accountRepository.save(central);
            Transaction commission = new Transaction("commission_transfert", frais, frais, central.getSolde());
            commission.setAccount(central);
            commission.setExpediteurId(expediteur.getId());
            commission.setDestinataireId(destinataire.getId());
            transactionRepository.save(commission);
        }

        return sent;
    }

    public List<Transaction> getTransactions(Long accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new IllegalArgumentException("Compte introuvable");
        }
        return transactionRepository.findByAccountIdOrderByDateDesc(accountId);
    }
}
