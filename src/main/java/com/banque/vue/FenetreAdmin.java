package com.banque.vue;

import com.banque.modele.Utilisateur;

/** Espace administrateur (agent bancaire) : un onglet par domaine de gestion. */
public class FenetreAdmin extends FenetreBase {

    public FenetreAdmin(Utilisateur administrateur) {
        super("Espace administrateur", administrateur);
        ajouterOnglet("Clients", new PanneauClients());
        ajouterOnglet("Comptes", new PanneauComptes(administrateur));
        ajouterOnglet("Opérations", new PanneauOperations(administrateur));
        ajouterOnglet("Agences", new PanneauAgences());
        ajouterOnglet("Utilisateurs", new PanneauUtilisateurs(administrateur));
        ajouterOnglet("Statistiques", new PanneauStatistiques());
    }
}
