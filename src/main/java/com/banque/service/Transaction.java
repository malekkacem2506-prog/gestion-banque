package com.banque.service;

import com.banque.util.ConnexionBD;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Exécute plusieurs requêtes comme un tout indivisible (« tout ou rien »).
 *
 * <pre>
 *   setAutoCommit(false)  → les modifications restent provisoires
 *   ... requêtes ...
 *   commit()              → tout est enregistré définitivement
 *   rollback()            → en cas d'erreur, tout est annulé
 * </pre>
 *
 * Fonctionne parce que tous les DAO utilisent la MÊME connexion (singleton ConnexionBD).
 * Le virement (OperationService.effectuerVirement) écrit ces étapes explicitement pour la lisibilité ;
 * les autres opérations (dépôt, retrait, ouverture de compte, intérêts) réutilisent cette classe.
 */
final class Transaction {

    /** Le travail à exécuter dans la transaction. */
    @FunctionalInterface
    interface Travail {
        void executer() throws SQLException;
    }

    private Transaction() {
    }

    static void executer(Travail travail) {
        Connection connexion = null;
        try {
            connexion = ConnexionBD.getInstance().getConnexion();
            connexion.setAutoCommit(false);
            travail.executer();
            connexion.commit();
        } catch (SQLException e) {
            annuler(connexion);
            throw new ErreurTechniqueException(e);
        } catch (RuntimeException e) {
            annuler(connexion);
            throw e;
        } finally {
            retablirAutoCommit(connexion);
        }
    }

    /** rollback() : annule toutes les modifications depuis setAutoCommit(false). */
    static void annuler(Connection connexion) {
        if (connexion != null) {
            try {
                connexion.rollback();
            } catch (SQLException e) {
                System.err.println("Échec du rollback : " + e.getMessage());
            }
        }
    }

    /** Remet la connexion dans son mode normal (chaque requête validée immédiatement). */
    static void retablirAutoCommit(Connection connexion) {
        if (connexion != null) {
            try {
                connexion.setAutoCommit(true);
            } catch (SQLException e) {
                System.err.println("Impossible de rétablir l'autocommit : " + e.getMessage());
            }
        }
    }
}
