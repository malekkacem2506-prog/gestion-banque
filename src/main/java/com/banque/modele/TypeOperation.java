package com.banque.modele;

/** Type d'une opération (colonne operation.type). */
public enum TypeOperation {
    DEPOT("Dépôt"),
    RETRAIT("Retrait"),
    VIREMENT("Virement"),
    INTERET("Intérêts");

    private final String libelle;

    TypeOperation(String libelle) {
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
