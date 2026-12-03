package com.banque.modele;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/** Chiffres clés affichés dans l'onglet « Statistiques » de l'administrateur. */
public class Statistiques {

    private int nombreClients;
    private int nombreAgences;
    private Map<StatutCompte, Integer> comptesParStatut = new EnumMap<>(StatutCompte.class);
    private Map<TypeCompte, BigDecimal> encoursParType = new EnumMap<>(TypeCompte.class);
    private Map<TypeOperation, Integer> nombreOperationsParType = new EnumMap<>(TypeOperation.class);
    private Map<TypeOperation, BigDecimal> montantOperationsParType = new EnumMap<>(TypeOperation.class);

    public int getNombreClients() {
        return nombreClients;
    }

    public void setNombreClients(int nombreClients) {
        this.nombreClients = nombreClients;
    }

    public int getNombreAgences() {
        return nombreAgences;
    }

    public void setNombreAgences(int nombreAgences) {
        this.nombreAgences = nombreAgences;
    }

    public Map<StatutCompte, Integer> getComptesParStatut() {
        return comptesParStatut;
    }

    public void setComptesParStatut(Map<StatutCompte, Integer> comptesParStatut) {
        this.comptesParStatut = comptesParStatut;
    }

    public Map<TypeCompte, BigDecimal> getEncoursParType() {
        return encoursParType;
    }

    public void setEncoursParType(Map<TypeCompte, BigDecimal> encoursParType) {
        this.encoursParType = encoursParType;
    }

    public Map<TypeOperation, Integer> getNombreOperationsParType() {
        return nombreOperationsParType;
    }

    public void setNombreOperationsParType(Map<TypeOperation, Integer> nombreOperationsParType) {
        this.nombreOperationsParType = nombreOperationsParType;
    }

    public Map<TypeOperation, BigDecimal> getMontantOperationsParType() {
        return montantOperationsParType;
    }

    public void setMontantOperationsParType(Map<TypeOperation, BigDecimal> montantOperationsParType) {
        this.montantOperationsParType = montantOperationsParType;
    }

    /** Nombre total de comptes, tous statuts confondus. */
    public int getNombreComptes() {
        return comptesParStatut.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Somme de tous les soldes. */
    public BigDecimal getEncoursTotal() {
        return encoursParType.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
