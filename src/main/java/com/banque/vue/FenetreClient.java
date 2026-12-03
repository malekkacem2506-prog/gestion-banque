package com.banque.vue;

import com.banque.modele.Utilisateur;

/**
 * Espace client : uniquement SES comptes, SES opérations, ses virements et ses coordonnées.
 * Toutes les données passent par des méthodes de service qui reçoivent l'utilisateur connecté
 * et filtrent selon son identifiant client.
 */
public class FenetreClient extends FenetreBase {

    public FenetreClient(Utilisateur client) {
        super("Espace client", client);
        ajouterOnglet("Mes comptes", new PanneauMesComptes(client));
        ajouterOnglet("Effectuer un virement", new PanneauVirement(client));
        ajouterOnglet("Historique", new PanneauOperations(client));
        ajouterOnglet("Mes coordonnées", new PanneauCoordonnees(client));
    }
}
