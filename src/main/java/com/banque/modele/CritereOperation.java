package com.banque.modele;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Critères de recherche des opérations. Chaque critère laissé à null est ignoré.
 * Exemple : seul {@code type = RETRAIT} renseigné → tous les retraits.
 */
public class CritereOperation {

    /** Opérations où ce compte est source OU destination. */
    private Integer idCompte;
    /** Opérations concernant au moins un compte dont ce client est titulaire. */
    private Integer idClient;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private TypeOperation type;
    private BigDecimal montantMin;
    private BigDecimal montantMax;

    public Integer getIdCompte() {
        return idCompte;
    }

    public void setIdCompte(Integer idCompte) {
        this.idCompte = idCompte;
    }

    public Integer getIdClient() {
        return idClient;
    }

    public void setIdClient(Integer idClient) {
        this.idClient = idClient;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public TypeOperation getType() {
        return type;
    }

    public void setType(TypeOperation type) {
        this.type = type;
    }

    public BigDecimal getMontantMin() {
        return montantMin;
    }

    public void setMontantMin(BigDecimal montantMin) {
        this.montantMin = montantMin;
    }

    public BigDecimal getMontantMax() {
        return montantMax;
    }

    public void setMontantMax(BigDecimal montantMax) {
        this.montantMax = montantMax;
    }
}
