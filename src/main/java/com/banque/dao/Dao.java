package com.banque.dao;

import java.sql.SQLException;
import java.util.List;

/**
 * Opérations CRUD communes à tous les DAO (Create, Read, Update, Delete).
 * Chaque DAO spécifique (ClientDao, CompteDao…) hérite de cette interface et ajoute ses propres recherches.
 *
 * @param <T> le type d'entité géré (Client, Compte…)
 */
public interface Dao<T> {

    /** Insère l'entité, lui affecte l'identifiant généré par MySQL et retourne cet identifiant. */
    int ajouter(T entite) throws SQLException;

    /** Met à jour l'entité ; retourne false si aucune ligne n'a cet identifiant. */
    boolean modifier(T entite) throws SQLException;

    /** Supprime la ligne ; retourne false si elle n'existait pas. */
    boolean supprimer(int id) throws SQLException;

    /** Retourne l'entité, ou null si l'identifiant n'existe pas. */
    T trouverParId(int id) throws SQLException;

    List<T> trouverTous() throws SQLException;
}
