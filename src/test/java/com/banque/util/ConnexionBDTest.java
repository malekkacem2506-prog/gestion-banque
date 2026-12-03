package com.banque.util;

import com.banque.JeuDeDonnees;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de la connexion à la base (nécessite MySQL démarré et db.properties configuré).
 */
class ConnexionBDTest {

    @BeforeAll
    static void base() {
        JeuDeDonnees.exigerBaseDeDonnees();
    }

    @Test
    void laConnexionEstValide() throws SQLException {
        Connection connexion = ConnexionBD.getInstance().getConnexion();
        assertTrue(connexion.isValid(2), "La connexion à MySQL devrait être valide");
    }

    @Test
    void getInstanceRetourneToujoursLeMemeObjet() {
        // Principe du Singleton : une seule instance dans toute l'application
        assertSame(ConnexionBD.getInstance(), ConnexionBD.getInstance());
    }

    @Test
    void laConnexionEstReutilisee() throws SQLException {
        Connection premiere = ConnexionBD.getInstance().getConnexion();
        Connection seconde = ConnexionBD.getInstance().getConnexion();
        assertSame(premiere, seconde, "La même connexion doit être réutilisée tant qu'elle est valide");
    }
}
