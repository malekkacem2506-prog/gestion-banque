package com.banque.service;

/**
 * Levée quand une règle de gestion est violée (solde insuffisant, plafond dépassé, compte bloqué…)
 * ou quand une saisie est invalide. Son message, en français, est affiché tel quel à l'utilisateur.
 *
 * <p>C'est une exception <b>vérifiée</b> (elle hérite de Exception) : le compilateur oblige la vue
 * à la traiter, on ne peut donc pas « oublier » d'afficher un refus.</p>
 */
public class RegleMetierException extends Exception {

    public RegleMetierException(String message) {
        super(message);
    }
}
