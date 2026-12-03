package com.banque.service;

import com.banque.JeuDeDonnees;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.sql.SQLException;

/** Base commune des tests de services : base requise + jeu de données neuf pour chaque test. */
abstract class TestServiceBase {

    protected JeuDeDonnees donnees;

    @BeforeAll
    static void verifierBase() {
        JeuDeDonnees.exigerBaseDeDonnees();
    }

    @BeforeEach
    void preparer() {
        donnees = new JeuDeDonnees();
    }

    @AfterEach
    void nettoyer() throws SQLException {
        donnees.nettoyer();
    }
}
