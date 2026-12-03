package com.banque.modele;

/** Statut d'un compte bancaire (colonne compte.statut). */
public enum StatutCompte {
    ACTIF("Actif"),
    BLOQUE("Bloqué"),
    FERME("Fermé");

    private final String libelle;

    StatutCompte(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
