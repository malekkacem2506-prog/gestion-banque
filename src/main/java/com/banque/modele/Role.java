package com.banque.modele;

/** Rôle d'un utilisateur de l'application (colonne utilisateur.role). */
public enum Role {
    ADMIN("Administrateur"),
    CLIENT("Client");

    private final String libelle;

    Role(String libelle) {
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
