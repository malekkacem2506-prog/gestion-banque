package com.banque.modele;

/**
 * Lien « client titulaire d'un compte » (table d'association titulaire_compte).
 * Elle réalise la relation N:M : un client a plusieurs comptes, un compte joint a plusieurs titulaires.
 */
public class TitulaireCompte {

    private int idClient;
    private int idCompte;

    public TitulaireCompte() {
    }

    public TitulaireCompte(int idClient, int idCompte) {
        this.idClient = idClient;
        this.idCompte = idCompte;
    }

    public int getIdClient() {
        return idClient;
    }

    public void setIdClient(int idClient) {
        this.idClient = idClient;
    }

    public int getIdCompte() {
        return idCompte;
    }

    public void setIdCompte(int idCompte) {
        this.idCompte = idCompte;
    }

    @Override
    public String toString() {
        return "Client " + idClient + " — Compte " + idCompte;
    }
}
