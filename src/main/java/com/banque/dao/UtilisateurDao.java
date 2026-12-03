package com.banque.dao;

import com.banque.modele.Utilisateur;

import java.sql.SQLException;

/** Accès aux données de la table utilisateur. */
public interface UtilisateurDao extends Dao<Utilisateur> {

    /** Retourne l'utilisateur ayant ce login, ou null (utilisé à la connexion). */
    Utilisateur trouverParLogin(String login) throws SQLException;

    /** Retourne le compte de connexion associé à une fiche client, ou null. */
    Utilisateur trouverParClient(int idClient) throws SQLException;

    boolean modifierMotDePasse(int idUtilisateur, String nouveauHash) throws SQLException;

    int compterAdministrateurs() throws SQLException;
}
