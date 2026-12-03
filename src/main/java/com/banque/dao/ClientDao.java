package com.banque.dao;

import com.banque.modele.Client;

import java.sql.SQLException;
import java.util.List;

/** Accès aux données de la table client. */
public interface ClientDao extends Dao<Client> {

    /** Recherche par nom, prénom, CIN ou email (recherche partielle, insensible à la casse). */
    List<Client> rechercher(String motCle) throws SQLException;

    Client trouverParCin(String cin) throws SQLException;

    Client trouverParEmail(String email) throws SQLException;

    int compter() throws SQLException;
}
