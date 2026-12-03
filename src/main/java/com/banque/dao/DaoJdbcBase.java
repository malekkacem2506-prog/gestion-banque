package com.banque.dao;

import com.banque.util.ConnexionBD;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Code commun aux implémentations JDBC des DAO.
 *
 * <p>Règle de sécurité : <b>toutes</b> les requêtes passent par un {@link PreparedStatement}.
 * Les valeurs saisies par l'utilisateur sont envoyées séparément du texte SQL (les « ? »),
 * MySQL ne peut donc jamais les interpréter comme du code SQL : l'injection SQL est impossible.</p>
 *
 * <p>Les {@code PreparedStatement} et {@code ResultSet} sont fermés par des try-with-resources,
 * mais jamais la connexion, qui est partagée (singleton) et peut participer à une transaction.</p>
 */
abstract class DaoJdbcBase {

    /** Connexion partagée de l'application. */
    protected Connection connexion() throws SQLException {
        return ConnexionBD.getInstance().getConnexion();
    }

    /**
     * Construit la liste des paramètres d'une requête, dans l'ordre des « ? ».
     * (Arrays.asList accepte les valeurs null, contrairement à List.of.)
     */
    protected static List<Object> parametres(Object... valeurs) {
        return new ArrayList<>(Arrays.asList(valeurs));
    }

    /** Renseigne les « ? » d'une requête dans l'ordre, en gérant les valeurs null. */
    protected void lierParametres(PreparedStatement ps, List<Object> parametres) throws SQLException {
        for (int i = 0; i < parametres.size(); i++) {
            Object valeur = parametres.get(i);
            if (valeur == null) {
                ps.setNull(i + 1, Types.NULL);
            } else if (valeur instanceof Enum<?> e) {
                ps.setString(i + 1, e.name());   // les ENUM MySQL attendent le nom : 'COURANT', 'ACTIF'…
            } else {
                ps.setObject(i + 1, valeur);     // Integer, String, BigDecimal, LocalDate, LocalDateTime
            }
        }
    }

    /**
     * Transforme la ligne courante d'un ResultSet en objet Java (une méthode « lire » par DAO).
     */
    @FunctionalInterface
    protected interface LecteurLigne<T> {
        T lire(ResultSet rs) throws SQLException;
    }

    /** Exécute un SELECT et convertit chaque ligne avec le lecteur fourni. */
    protected <T> List<T> executerRequete(String sql, List<Object> parametres, LecteurLigne<T> lecteur)
            throws SQLException {
        List<T> resultats = new ArrayList<>();
        try (PreparedStatement ps = connexion().prepareStatement(sql)) {
            lierParametres(ps, parametres);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultats.add(lecteur.lire(rs));
                }
            }
        }
        return resultats;
    }

    /** Exécute un SELECT qui retourne au plus une ligne ; retourne null si aucune ligne. */
    protected <T> T executerRequeteUnique(String sql, List<Object> parametres, LecteurLigne<T> lecteur)
            throws SQLException {
        List<T> resultats = executerRequete(sql, parametres, lecteur);
        return resultats.isEmpty() ? null : resultats.get(0);
    }

    /** Exécute un INSERT et retourne l'identifiant AUTO_INCREMENT généré. */
    protected int executerInsertion(String sql, List<Object> parametres) throws SQLException {
        try (PreparedStatement ps = connexion().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            lierParametres(ps, parametres);
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                return cles.getInt(1);
            }
        }
    }

    /** Exécute un UPDATE ou un DELETE et retourne le nombre de lignes modifiées. */
    protected int executerMiseAJour(String sql, List<Object> parametres) throws SQLException {
        try (PreparedStatement ps = connexion().prepareStatement(sql)) {
            lierParametres(ps, parametres);
            return ps.executeUpdate();
        }
    }

    /** Exécute une requête qui retourne un seul nombre (COUNT, SUM…). */
    protected BigDecimal executerCalcul(String sql, List<Object> parametres) throws SQLException {
        try (PreparedStatement ps = connexion().prepareStatement(sql)) {
            lierParametres(ps, parametres);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                BigDecimal resultat = rs.getBigDecimal(1);
                return resultat == null ? BigDecimal.ZERO : resultat;
            }
        }
    }

    /** Lit une colonne entière pouvant être NULL (getInt retournerait 0 au lieu de null). */
    protected static Integer lireEntierNullable(ResultSet rs, String colonne) throws SQLException {
        int valeur = rs.getInt(colonne);
        return rs.wasNull() ? null : valeur;
    }
}
