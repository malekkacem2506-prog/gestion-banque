package com.banque.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Une opération bancaire (table operation).
 *
 * <p>Signification de idCompteSource selon le type :
 * DEPOT et INTERET : compte crédité ; RETRAIT : compte débité ;
 * VIREMENT : compte débité (idCompteDestination = compte crédité).</p>
 */
public class Operation {

    private int id;
    private TypeOperation type;
    private BigDecimal montant;
    private LocalDateTime dateOperation;
    private int idCompteSource;
    /** {@code Integer} et non {@code int} : vaut null si l'opération n'est pas un virement. */
    private Integer idCompteDestination;
    private String libelle;

    // Champs d'affichage remplis par jointure
    private String numeroCompteSource;
    private String numeroCompteDestination;

    public Operation() {
    }

    public Operation(TypeOperation type, BigDecimal montant, LocalDateTime dateOperation,
                     int idCompteSource, Integer idCompteDestination, String libelle) {
        this.type = type;
        this.montant = montant;
        this.dateOperation = dateOperation;
        this.idCompteSource = idCompteSource;
        this.idCompteDestination = idCompteDestination;
        this.libelle = libelle;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public TypeOperation getType() {
        return type;
    }

    public void setType(TypeOperation type) {
        this.type = type;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public LocalDateTime getDateOperation() {
        return dateOperation;
    }

    public void setDateOperation(LocalDateTime dateOperation) {
        this.dateOperation = dateOperation;
    }

    public int getIdCompteSource() {
        return idCompteSource;
    }

    public void setIdCompteSource(int idCompteSource) {
        this.idCompteSource = idCompteSource;
    }

    public Integer getIdCompteDestination() {
        return idCompteDestination;
    }

    public void setIdCompteDestination(Integer idCompteDestination) {
        this.idCompteDestination = idCompteDestination;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public String getNumeroCompteSource() {
        return numeroCompteSource;
    }

    public void setNumeroCompteSource(String numeroCompteSource) {
        this.numeroCompteSource = numeroCompteSource;
    }

    public String getNumeroCompteDestination() {
        return numeroCompteDestination;
    }

    public void setNumeroCompteDestination(String numeroCompteDestination) {
        this.numeroCompteDestination = numeroCompteDestination;
    }

    @Override
    public String toString() {
        return type + " de " + montant + " TND (" + dateOperation + ")";
    }
}
