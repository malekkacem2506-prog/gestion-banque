package com.banque.modele;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Un compte bancaire (table compte).
 *
 * <p>Les montants sont des {@link BigDecimal} (jamais des double) : un double ne peut pas
 * représenter exactement 0,1 et les erreurs d'arrondi sont inacceptables pour de l'argent.</p>
 */
public class Compte {

    private int id;
    private String numero;
    private TypeCompte type;
    private BigDecimal solde = BigDecimal.ZERO;
    private BigDecimal decouvertAutorise = BigDecimal.ZERO;
    /** Taux annuel sous forme décimale : 0.0350 signifie 3,5 %. */
    private BigDecimal tauxInteret = BigDecimal.ZERO;
    private StatutCompte statut = StatutCompte.ACTIF;
    private LocalDate dateOuverture;
    private int idAgence;

    // Champs d'affichage, remplis par le DAO grâce à des jointures (pas des colonnes de la table compte)
    private String codeAgence;
    private String titulaires;

    public Compte() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public TypeCompte getType() {
        return type;
    }

    public void setType(TypeCompte type) {
        this.type = type;
    }

    public BigDecimal getSolde() {
        return solde;
    }

    public void setSolde(BigDecimal solde) {
        this.solde = solde;
    }

    public BigDecimal getDecouvertAutorise() {
        return decouvertAutorise;
    }

    public void setDecouvertAutorise(BigDecimal decouvertAutorise) {
        this.decouvertAutorise = decouvertAutorise;
    }

    public BigDecimal getTauxInteret() {
        return tauxInteret;
    }

    public void setTauxInteret(BigDecimal tauxInteret) {
        this.tauxInteret = tauxInteret;
    }

    public StatutCompte getStatut() {
        return statut;
    }

    public void setStatut(StatutCompte statut) {
        this.statut = statut;
    }

    public LocalDate getDateOuverture() {
        return dateOuverture;
    }

    public void setDateOuverture(LocalDate dateOuverture) {
        this.dateOuverture = dateOuverture;
    }

    public int getIdAgence() {
        return idAgence;
    }

    public void setIdAgence(int idAgence) {
        this.idAgence = idAgence;
    }

    public String getCodeAgence() {
        return codeAgence;
    }

    public void setCodeAgence(String codeAgence) {
        this.codeAgence = codeAgence;
    }

    /** Noms des titulaires séparés par des virgules (affichage uniquement). */
    public String getTitulaires() {
        return titulaires;
    }

    public void setTitulaires(String titulaires) {
        this.titulaires = titulaires;
    }

    /** Texte affiché dans les listes déroulantes, ex. « SOU-000001 — Courant (Actif) ». */
    @Override
    public String toString() {
        return numero + " — " + type + " (" + statut + ")";
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Compte autre && autre.id == id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
