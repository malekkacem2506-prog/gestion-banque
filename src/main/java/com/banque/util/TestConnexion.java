package com.banque.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Programme de vérification (phase 1) : se connecte à MySQL avec db.properties,
 * affiche la version du serveur et le nombre de lignes de chaque table.
 *
 * <p>Lancement : {@code mvn -q compile exec:java}</p>
 */
public final class TestConnexion {

    /** Requête fixe, sans aucune donnée saisie par l'utilisateur. */
    private static final String SQL_COMPTAGE = """
            SELECT VERSION() AS version,
                   (SELECT COUNT(*) FROM agence)           AS agences,
                   (SELECT COUNT(*) FROM client)           AS clients,
                   (SELECT COUNT(*) FROM compte)           AS comptes,
                   (SELECT COUNT(*) FROM titulaire_compte) AS titulaires,
                   (SELECT COUNT(*) FROM operation)        AS operations,
                   (SELECT COUNT(*) FROM utilisateur)      AS utilisateurs
            """;

    private TestConnexion() {
    }

    public static void main(String[] args) {
        ConnexionBD bd;
        try {
            bd = ConnexionBD.getInstance();
        } catch (IllegalStateException e) {
            // db.properties absent ou incomplet
            System.err.println(e.getMessage());
            return;
        }
        try {
            Connection connexion = bd.getConnexion();
            try (PreparedStatement ps = connexion.prepareStatement(SQL_COMPTAGE);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                System.out.println("Connexion réussie à MySQL " + rs.getString("version"));
                System.out.println("  agences          : " + rs.getInt("agences"));
                System.out.println("  clients          : " + rs.getInt("clients"));
                System.out.println("  comptes          : " + rs.getInt("comptes"));
                System.out.println("  titulaire_compte : " + rs.getInt("titulaires"));
                System.out.println("  operations       : " + rs.getInt("operations"));
                System.out.println("  utilisateurs     : " + rs.getInt("utilisateurs"));
            }
        } catch (SQLException e) {
            System.err.println("Échec de la connexion : " + e.getMessage());
            System.err.println("Vérifiez que MySQL est démarré, que les scripts SQL ont été exécutés "
                    + "et que db.properties est correct.");
        } finally {
            bd.fermer();
        }
    }
}
