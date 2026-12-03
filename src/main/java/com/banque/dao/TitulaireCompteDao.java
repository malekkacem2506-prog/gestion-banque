package com.banque.dao;

import com.banque.modele.Client;
import com.banque.modele.TitulaireCompte;

import java.sql.SQLException;
import java.util.List;

/**
 * Accès aux données de la table d'association titulaire_compte.
 * Elle n'hérite pas de {@link Dao} car sa clé primaire est composée de deux colonnes
 * (id_client, id_compte) : un simple « int id » ne suffit pas pour l'identifier.
 */
public interface TitulaireCompteDao {

    void ajouter(TitulaireCompte lien) throws SQLException;

    boolean supprimer(int idClient, int idCompte) throws SQLException;

    List<TitulaireCompte> trouverTous() throws SQLException;

    /** Les clients titulaires d'un compte (deux ou plus pour un compte joint). */
    List<Client> trouverTitulaires(int idCompte) throws SQLException;

    boolean estTitulaire(int idClient, int idCompte) throws SQLException;

    int compterComptesDuClient(int idClient) throws SQLException;

    int compterTitulaires(int idCompte) throws SQLException;
}
