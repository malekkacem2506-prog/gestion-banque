package com.banque.web;

import com.banque.modele.Compte;
import com.banque.modele.CritereOperation;
import com.banque.modele.Operation;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import com.banque.service.CompteService;
import com.banque.service.OperationService;
import com.banque.service.RegleMetierException;

import java.util.List;

/**
 * Historique des opérations avec filtres (compte, période, type, montant), partagé par
 * l'administrateur (toutes les opérations) et le client (uniquement les siennes).
 */
final class VueOperations {

    private VueOperations() {
    }

    static String filtresEtTableau(Requete r, String action, CompteService compteService,
                                   OperationService operationService) throws RegleMetierException {
        Utilisateur u = r.utilisateur();
        StringBuilder html = new StringBuilder("<form method=\"get\" action=\"" + action + "\" class=\"filtres\">");
        if (u.estAdmin()) {
            html.append(Html.champ("N° de compte", "numero", r.param("numero"), "text", "placeholder=\"ex. SOU-000001\""));
        } else {
            html.append(Html.liste("Compte", "compte",
                    Pages.optionsComptes(compteService.mesComptes(u), "Tous mes comptes"), r.param("compte")));
        }
        html.append(Html.champ("Du", "du", r.param("du"), "date", ""))
                .append(Html.champ("Au", "au", r.param("au"), "date", ""))
                .append(Html.liste("Type", "type", Pages.options(TypeOperation.values(), "Tous"), r.param("type")))
                .append(Html.champ("Montant min", "min", r.param("min"), "text", "size=\"8\""))
                .append(Html.champ("Montant max", "max", r.param("max"), "text", "size=\"8\""))
                .append("<button>Filtrer</button> <a class=\"bouton secondaire\" href=\"").append(action)
                .append("\">Réinitialiser</a></form>");

        List<Operation> operations;
        try {
            operations = rechercher(r, u, compteService, operationService);
        } catch (RegleMetierException e) {
            return html + "<div class=\"message erreur\">" + Html.e(e.getMessage()) + "</div>";
        }

        html.append("<p class=\"resume\">").append(operations.size())
                .append(" opération(s) — cliquez sur un en-tête de colonne pour trier.</p>")
                .append(Html.debutTableau("Date", "Type", "Montant (TND)", "Compte", "Vers (virement)", "Libellé"));
        for (Operation op : operations) {
            html.append("<tr>").append(Html.tdDateHeure(op.getDateOperation())).append(Html.td(op.getType()))
                    .append(Html.tdMontant(op.getMontant())).append(Html.td(op.getNumeroCompteSource()))
                    .append(Html.td(op.getNumeroCompteDestination())).append(Html.tdLong(op.getLibelle())).append("</tr>");
        }
        return html.append(Html.finTableau(operations.size(), "Aucune opération ne correspond aux critères.")).toString();
    }

    private static List<Operation> rechercher(Requete r, Utilisateur u, CompteService compteService,
                                              OperationService operationService) throws RegleMetierException {
        CritereOperation critere = new CritereOperation();
        critere.setDateDebut(Pages.dateOuNull(r.param("du"), "du"));
        critere.setDateFin(Pages.dateOuNull(r.param("au"), "au"));
        if (critere.getDateDebut() != null && critere.getDateFin() != null
                && critere.getDateDebut().isAfter(critere.getDateFin())) {
            throw new RegleMetierException("La date de début doit précéder la date de fin.");
        }
        critere.setType(Pages.enumOuNull(TypeOperation.class, r.param("type")));
        critere.setMontantMin(Pages.montantOuNull(r.param("min"), "Montant min"));
        critere.setMontantMax(Pages.montantOuNull(r.param("max"), "Montant max"));

        if (u.estAdmin()) {
            if (!r.param("numero").isBlank()) {
                Compte compte = compteService.trouverParNumero(r.param("numero"));
                if (compte == null) {
                    throw new RegleMetierException("Aucun compte ne porte le numéro « " + r.param("numero").trim() + " ».");
                }
                critere.setIdCompte(compte.getId());
            }
            return operationService.rechercher(critere);
        }
        critere.setIdCompte(r.paramEntierOuNull("compte"));
        // Le service impose le filtre sur le client connecté : il vérifie aussi que le compte est le sien
        return operationService.rechercherPourClient(u, critere);
    }
}
