package com.example.banque.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private Double montant;

    @Column(nullable = false)
    private Double frais = 0.0;

    @Column(nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    @Column(nullable = false)
    private Double soldeApres;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    private Long destinataireId;
    private Long expediteurId;
    private String banqueTiers;
    private Double montantOriginal;

    public Transaction() {
    }

    public Transaction(String type, Double montant, Double frais, Double soldeApres) {
        this.type = type;
        this.montant = montant;
        this.frais = frais;
        this.soldeApres = soldeApres;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Double getMontant() {
        return montant;
    }

    public void setMontant(Double montant) {
        this.montant = montant;
    }

    public Double getFrais() {
        return frais;
    }

    public void setFrais(Double frais) {
        this.frais = frais;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public Double getSoldeApres() {
        return soldeApres;
    }

    public void setSoldeApres(Double soldeApres) {
        this.soldeApres = soldeApres;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Long getDestinataireId() {
        return destinataireId;
    }

    public void setDestinataireId(Long destinataireId) {
        this.destinataireId = destinataireId;
    }

    public Long getExpediteurId() {
        return expediteurId;
    }

    public void setExpediteurId(Long expediteurId) {
        this.expediteurId = expediteurId;
    }

    public String getBanqueTiers() {
        return banqueTiers;
    }

    public void setBanqueTiers(String banqueTiers) {
        this.banqueTiers = banqueTiers;
    }

    public Double getMontantOriginal() {
        return montantOriginal;
    }

    public void setMontantOriginal(Double montantOriginal) {
        this.montantOriginal = montantOriginal;
    }
}
