package com.banque.modele;

/** Type d'un compte bancaire (colonne compte.type). */
public enum TypeCompte {
    COURANT("Courant"),
    EPARGNE("Épargne");

    private final String libelle;

    TypeCompte(String libelle) {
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
