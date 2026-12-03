package com.banque.web;

import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.CritereOperation;
import com.banque.modele.Operation;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.TypeOperation;
import com.banque.service.RegleMetierException;
import com.banque.util.FormatUtil;
import com.banque.util.ValidationUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Administration des comptes : liste filtrée, ouverture, fiche détaillée (opérations au guichet,
 * statut, conditions, titulaires) et versement des intérêts.
 */
final class PagesAdminComptes extends Pages {

    @Override
    void enregistrer(Routeur routeur) {
        routeur.get("/admin/comptes", Routeur.Acces.ADMIN, this::liste);
        routeur.get("/admin/comptes/nouveau", Routeur.Acces.ADMIN, r -> formulaireOuverture(r, null));
        routeur.post("/admin/comptes/nouveau", Routeur.Acces.ADMIN, this::ouvrir);
        routeur.get("/admin/comptes/detail", Routeur.Acces.ADMIN, this::detail);
        routeur.post("/admin/comptes/operation", Routeur.Acces.ADMIN, this::operation);
        routeur.post("/admin/comptes/statut", Routeur.Acces.ADMIN, this::changerStatut);
        routeur.post("/admin/comptes/conditions", Routeur.Acces.ADMIN, this::modifierConditions);
        routeur.post("/admin/comptes/titulaires", Routeur.Acces.ADMIN, this::titulaires);
        routeur.post("/admin/comptes/supprimer", Routeur.Acces.ADMIN, this::supprimer);
        routeur.post("/admin/interets", Routeur.Acces.ADMIN, this::verserInterets);
    }

    // =====================================================================
    //  Liste avec filtres et tri par solde
    // =====================================================================

    private void liste(Requete r) throws IOException, RegleMetierException {
        TypeCompte type = enumOuNull(TypeCompte.class, r.param("type"));
        StatutCompte statut = enumOuNull(StatutCompte.class, r.param("statut"));
        Integer idAgence = r.paramEntierOuNull("agence");
        List<Compte> comptes = new ArrayList<>(compteService.filtrer(type, statut, idAgence));
        if ("solde".equals(r.param("tri"))) {
            comptes.sort(Comparator.comparing(Compte::getSolde).reversed());
        }

        StringBuilder html = new StringBuilder("<form method=\"get\" action=\"/admin/comptes\" class=\"filtres\">")
                .append(Html.liste("Type", "type", options(TypeCompte.values(), "Tous"), r.param("type")))
                .append(Html.liste("Statut", "statut", options(StatutCompte.values(), "Tous"), r.param("statut")))
                .append(Html.liste("Agence", "agence", optionsAgences("Toutes"), r.param("agence")))
                .append(Html.liste("Tri", "tri", choix("", "Par numéro", "solde", "Par solde (décroissant)"), r.param("tri")))
                .append("<button>Filtrer</button> <a class=\"bouton secondaire\" href=\"/admin/comptes\">Réinitialiser</a>")
                .append(" <a class=\"bouton\" href=\"/admin/comptes/nouveau\">+ Ouvrir un compte</a></form>");

        BigDecimal total = BigDecimal.ZERO;
        StringBuilder lignes = new StringBuilder();
        for (Compte c : comptes) {
            total = total.add(c.getSolde());
            lignes.append("<tr>").append(Html.td(c.getNumero())).append(Html.td(c.getType()))
                    .append(Html.tdLong(c.getTitulaires())).append(Html.td(c.getCodeAgence()))
                    .append(Html.tdMontant(c.getSolde())).append(Html.tdMontant(c.getDecouvertAutorise()))
                    .append(Html.td(c.getType() == TypeCompte.EPARGNE ? FormatUtil.pourcentage(c.getTauxInteret()) : "—"))
                    .append(statut(c)).append(Html.tdDate(c.getDateOuverture()))
                    .append("<td><a class=\"bouton petit\" href=\"/admin/comptes/detail?id=").append(c.getId())
                    .append("\">Gérer</a></td></tr>");
        }
        html.append("<p class=\"resume\">").append(comptes.size()).append(" compte(s) — total des soldes : <b>")
                .append(Html.e(FormatUtil.montant(total))).append("</b></p>")
                .append(Html.debutTableau("Numéro", "Type", "Titulaire(s)", "Agence", "Solde (TND)", "Découvert",
                        "Taux annuel", "Statut", "Ouvert le", ""))
                .append(lignes).append(Html.finTableau(comptes.size(), "Aucun compte ne correspond aux filtres."))
                .append("<div class=\"carte\"><h2>Intérêts des comptes épargne</h2>")
                .append("<p>Crédite sur chaque compte épargne actif : solde × taux annuel / 12 "
                        + "(un compte déjà crédité ce mois-ci est ignoré).</p>")
                .append(Html.boutonAction("/admin/interets", Map.of(), "Verser les intérêts du mois",
                        "Verser les intérêts du mois sur tous les comptes épargne actifs ?", ""))
                .append("</div>");
        r.envoyerHtml(200, Html.page(r, "Comptes", html.toString()));
    }

    private static String statut(Compte c) {
        return "<td><span class=\"statut " + c.getStatut().name() + "\">" + Html.e(c.getStatut()) + "</span></td>";
    }

    // =====================================================================
    //  Ouverture d'un compte
    // =====================================================================

    private void formulaireOuverture(Requete r, String erreur) throws IOException {
        StringBuilder titulaires = new StringBuilder("<label>Titulaire(s) — Ctrl + clic pour un compte joint"
                + "<select name=\"titulaires\" multiple size=\"8\" required>");
        List<String> choisis = r.params("titulaires");
        for (var option : optionsClients(null).entrySet()) {
            titulaires.append("<option value=\"").append(option.getKey()).append("\"")
                    .append(choisis.contains(option.getKey()) ? " selected" : "").append(">")
                    .append(Html.e(option.getValue())).append("</option>");
        }
        titulaires.append("</select></label>");

        String contenu = (erreur == null ? "" : "<div class=\"message erreur\">" + Html.e(erreur) + "</div>")
                + "<form method=\"post\" action=\"/admin/comptes/nouveau\" class=\"carte formulaire\">"
                + Html.liste("Type", "type", options(TypeCompte.values(), null), r.param("type"))
                + Html.liste("Agence", "agence", optionsAgences(null), r.param("agence"))
                + Html.champ("Découvert autorisé en TND (compte courant)", "decouvert",
                r.param("decouvert").isEmpty() ? "0" : r.param("decouvert"))
                + Html.champ("Taux d'intérêt annuel en % (compte épargne)", "taux",
                r.param("taux").isEmpty() ? "0" : r.param("taux"))
                + titulaires
                + "<div><button>Ouvrir le compte</button> <a class=\"bouton secondaire\" href=\"/admin/comptes\">Annuler</a></div>"
                + "</form>";
        r.envoyerHtml(200, Html.page(r, "Ouvrir un compte", contenu));
    }

    private void ouvrir(Requete r) throws IOException {
        try {
            TypeCompte type = enumOuNull(TypeCompte.class, r.param("type"));
            List<Integer> titulaires = new ArrayList<>();
            for (String id : r.params("titulaires")) {
                titulaires.add(Integer.parseInt(id));
            }
            Compte c = compteService.ouvrirCompte(type, r.paramEntier("agence"),
                    decouvert(r), taux(r), titulaires);
            r.succes("Compte " + c.getNumero() + " ouvert avec succès.");
            r.rediriger("/admin/comptes/detail?id=" + c.getId());
        } catch (RegleMetierException | NumberFormatException e) {
            formulaireOuverture(r, e instanceof RegleMetierException ? e.getMessage() : "Titulaire invalide.");
        }
    }

    private static BigDecimal decouvert(Requete r) throws RegleMetierException {
        BigDecimal d = montantOuNull(r.param("decouvert"), "Découvert autorisé");
        return d == null ? BigDecimal.ZERO : d;
    }

    /** Le taux est saisi en pourcentage (3,5) et stocké en décimal (0.035). */
    private static BigDecimal taux(Requete r) throws RegleMetierException {
        BigDecimal pourcentage = montantOuNull(r.param("taux"), "Taux d'intérêt");
        return pourcentage == null ? BigDecimal.ZERO
                : pourcentage.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    // =====================================================================
    //  Fiche détaillée d'un compte
    // =====================================================================

    private void detail(Requete r) throws IOException, RegleMetierException {
        int id = r.paramEntier("id");
        Compte c = compteService.trouverParId(id);
        if (c == null) {
            throw new RegleMetierException("Compte introuvable.");
        }
        Map<String, String> cache = champ("id", id);
        StringBuilder html = new StringBuilder("<p><a href=\"/admin/comptes\">← Retour à la liste des comptes</a></p>");

        // Informations
        html.append("<div class=\"colonnes\"><div class=\"carte\"><h2>Informations</h2><table class=\"infos\">")
                .append("<tr><th>Type</th><td>").append(Html.e(c.getType())).append("</td></tr>")
                .append("<tr><th>Statut</th>").append(statut(c)).append("</tr>")
                .append("<tr><th>Solde</th><td class=\"grand").append(c.getSolde().signum() < 0 ? " negatif" : "")
                .append("\">").append(Html.e(FormatUtil.montant(c.getSolde()))).append("</td></tr>")
                .append("<tr><th>Découvert autorisé</th><td>").append(Html.e(FormatUtil.montant(c.getDecouvertAutorise()))).append("</td></tr>")
                .append("<tr><th>Taux annuel</th><td>").append(Html.e(FormatUtil.pourcentage(c.getTauxInteret()))).append("</td></tr>")
                .append("<tr><th>Agence</th><td>").append(Html.e(c.getCodeAgence())).append("</td></tr>")
                .append("<tr><th>Ouvert le</th><td>").append(Html.e(FormatUtil.date(c.getDateOuverture()))).append("</td></tr>")
                .append("</table><div class=\"boutons\">");
        if (c.getStatut() == StatutCompte.ACTIF) {
            html.append(Html.boutonAction("/admin/comptes/statut", Map.of("id", "" + id, "action", "bloquer"),
                    "Bloquer", "Bloquer ce compte ? Plus aucune opération ne sera possible.", "secondaire"));
        }
        if (c.getStatut() == StatutCompte.BLOQUE) {
            html.append(Html.boutonAction("/admin/comptes/statut", Map.of("id", "" + id, "action", "debloquer"),
                    "Débloquer", null, "secondaire"));
        }
        if (c.getStatut() != StatutCompte.FERME) {
            html.append(Html.boutonAction("/admin/comptes/statut", Map.of("id", "" + id, "action", "fermer"),
                    "Fermer le compte", "Fermer définitivement ce compte ?", "danger"));
        }
        html.append(Html.boutonAction("/admin/comptes/supprimer", cache, "Supprimer",
                "Supprimer définitivement ce compte ? (seulement s'il n'a aucune opération)", "danger"))
                .append("</div></div>");

        // Opérations au guichet
        html.append("<div class=\"carte\"><h2>Opération au guichet</h2>")
                .append("<form method=\"post\" action=\"/admin/comptes/operation\" class=\"formulaire\"")
                .append(" onsubmit=\"return confirm('Confirmer cette opération ?')\">")
                .append("<input type=\"hidden\" name=\"id\" value=\"").append(id).append("\">")
                .append(Html.liste("Opération", "type", choix("DEPOT", "Dépôt", "RETRAIT", "Retrait", "VIREMENT", "Virement"), "DEPOT"))
                .append(Html.champ("Montant (TND)", "montant", "", "text", "required"))
                .append(Html.champ("Compte destinataire (virement uniquement)", "destination", "", "text", "placeholder=\"ex. SOU-000013\""))
                .append(Html.champ("Libellé", "libelle", "", "text", "maxlength=\"150\""))
                .append("<button>Valider</button></form></div></div>");

        // Conditions et titulaires
        html.append("<div class=\"colonnes\"><div class=\"carte\"><h2>Conditions</h2>")
                .append("<form method=\"post\" action=\"/admin/comptes/conditions\" class=\"formulaire\">")
                .append("<input type=\"hidden\" name=\"id\" value=\"").append(id).append("\">")
                .append(Html.liste("Agence", "agence", optionsAgences(null), String.valueOf(c.getIdAgence())));
        if (c.getType() == TypeCompte.COURANT) {
            html.append(Html.champ("Découvert autorisé (TND)", "decouvert", c.getDecouvertAutorise().toPlainString()));
        } else {
            html.append(Html.champ("Taux annuel (%)", "taux",
                    c.getTauxInteret().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString()));
        }
        html.append("<button>Enregistrer</button></form></div>");

        html.append("<div class=\"carte\"><h2>Titulaires</h2><ul>");
        for (Client t : compteService.titulaires(id)) {
            html.append("<li>").append(Html.e(t.getNomComplet())).append(" (CIN ").append(Html.e(t.getCin())).append(") ")
                    .append(Html.boutonAction("/admin/comptes/titulaires",
                            Map.of("id", "" + id, "client", "" + t.getId(), "action", "retirer"),
                            "Retirer", "Retirer ce titulaire du compte ?", "petit secondaire"))
                    .append("</li>");
        }
        html.append("</ul><form method=\"post\" action=\"/admin/comptes/titulaires\" class=\"filtres\">")
                .append("<input type=\"hidden\" name=\"id\" value=\"").append(id).append("\">")
                .append("<input type=\"hidden\" name=\"action\" value=\"ajouter\">")
                .append(Html.liste("Ajouter un co-titulaire", "client", optionsClients(null), ""))
                .append("<button>Ajouter</button></form></div></div>");

        // Dernières opérations
        CritereOperation critere = new CritereOperation();
        critere.setIdCompte(id);
        List<Operation> operations = operationService.rechercher(critere);
        html.append("<h2>Opérations du compte</h2>")
                .append(Html.debutTableau("Date", "Type", "Montant (TND)", "Compte", "Vers (virement)", "Libellé"));
        for (Operation op : operations) {
            html.append("<tr>").append(Html.tdDateHeure(op.getDateOperation())).append(Html.td(op.getType()))
                    .append(Html.tdMontant(op.getMontant())).append(Html.td(op.getNumeroCompteSource()))
                    .append(Html.td(op.getNumeroCompteDestination())).append(Html.tdLong(op.getLibelle())).append("</tr>");
        }
        html.append(Html.finTableau(operations.size(), "Aucune opération sur ce compte."));
        r.envoyerHtml(200, Html.page(r, "Compte " + c.getNumero(), html.toString()));
    }

    private void operation(Requete r) throws IOException, RegleMetierException {
        int id = r.paramEntier("id");
        try {
            TypeOperation type = enumOuNull(TypeOperation.class, r.param("type"));
            BigDecimal montant = ValidationUtil.lireMontant(r.param("montant"));
            if (!ValidationUtil.montantValide(montant)) {
                throw new RegleMetierException("Le montant doit être un nombre positif (3 décimales au plus).");
            }
            if (type == TypeOperation.DEPOT) {
                operationService.effectuerDepot(id, montant, r.param("libelle"));
            } else if (type == TypeOperation.RETRAIT) {
                operationService.effectuerRetrait(id, montant, r.param("libelle"));
            } else if (type == TypeOperation.VIREMENT) {
                operationService.effectuerVirement(r.utilisateur(), id, r.param("destination"), montant, r.param("libelle"));
            } else {
                throw new RegleMetierException("Type d'opération invalide.");
            }
            r.succes(type + " de " + FormatUtil.montant(montant) + " effectué.");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/comptes/detail?id=" + id);
    }

    private void changerStatut(Requete r) throws IOException, RegleMetierException {
        int id = r.paramEntier("id");
        try {
            switch (r.param("action")) {
                case "bloquer" -> compteService.bloquer(id);
                case "debloquer" -> compteService.debloquer(id);
                case "fermer" -> compteService.fermer(id);
                default -> throw new RegleMetierException("Action inconnue.");
            }
            r.succes("Statut du compte mis à jour.");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/comptes/detail?id=" + id);
    }

    private void modifierConditions(Requete r) throws IOException, RegleMetierException {
        int id = r.paramEntier("id");
        try {
            compteService.modifierCompte(id, r.paramEntier("agence"), decouvert(r), taux(r));
            r.succes("Conditions du compte enregistrées.");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/comptes/detail?id=" + id);
    }

    private void titulaires(Requete r) throws IOException, RegleMetierException {
        int id = r.paramEntier("id");
        try {
            int idClient = r.paramEntier("client");
            if ("retirer".equals(r.param("action"))) {
                compteService.retirerTitulaire(id, idClient);
                r.succes("Titulaire retiré.");
            } else {
                compteService.ajouterTitulaire(id, idClient);
                r.succes("Titulaire ajouté : le compte est maintenant un compte joint.");
            }
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/comptes/detail?id=" + id);
    }

    private void supprimer(Requete r) throws IOException, RegleMetierException {
        int id = r.paramEntier("id");
        try {
            compteService.supprimer(id);
            r.succes("Compte supprimé.");
            r.rediriger("/admin/comptes");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
            r.rediriger("/admin/comptes/detail?id=" + id);
        }
    }

    private void verserInterets(Requete r) throws IOException {
        List<Operation> versements = operationService.verserInteretsDuMois();
        BigDecimal total = versements.stream().map(Operation::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (versements.isEmpty()) {
            r.erreur("Aucun intérêt à verser : les intérêts de ce mois ont déjà été versés.");
        } else {
            r.succes(versements.size() + " compte(s) crédité(s), total versé : " + FormatUtil.montant(total) + ".");
        }
        r.rediriger("/admin/comptes");
    }
}
