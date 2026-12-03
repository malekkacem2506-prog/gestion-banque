package com.banque.dao;

import com.banque.modele.Agence;

import java.sql.SQLException;

/** Accès aux données de la table agence. */
public interface AgenceDao extends Dao<Agence> {

    /** Retourne l'agence ayant ce code, ou null. */
    Agence trouverParCode(String code) throws SQLException;

    int compter() throws SQLException;
}
