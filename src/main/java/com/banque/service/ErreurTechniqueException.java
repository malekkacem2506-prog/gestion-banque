package com.banque.service;

import java.sql.SQLException;

/**
 * Erreur technique (base inaccessible, contrainte SQL violée…), par opposition à une règle métier.
 * Elle enveloppe la SQLException pour que la vue n'ait jamais à manipuler de classes JDBC,
 * et traduit les codes d'erreur MySQL les plus courants en message français compréhensible.
 */
public class ErreurTechniqueException extends RuntimeException {

    public ErreurTechniqueException(SQLException cause) {
        this(traduire(cause), cause);
    }

    public ErreurTechniqueException(String message, SQLException cause) {
        super(message, cause);
    }

    private static String traduire(SQLException e) {
        return switch (e.getErrorCode()) {
            case 1062 -> "Cette valeur existe déjà dans la base (doublon).";
            case 1451 -> "Suppression impossible : cet élément est encore utilisé par d'autres données.";
            case 1406 -> "Une valeur saisie est trop longue.";
            case 3819 -> "Donnée refusée par une contrainte de la base : " + e.getMessage();
            case 0 -> "Impossible de joindre la base de données. Vérifiez que MySQL est démarré.";
            default -> "Erreur de base de données : " + e.getMessage();
        };
    }
}
