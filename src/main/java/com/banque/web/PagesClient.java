package com.banque.web;

import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.Operation;
import com.banque.modele.TypeCompte;
import com.banque.modele.Utilisateur;
import com.banque.service.OperationService;
import com.banque.service.RegleMetierException;
import com.banque.util.FormatUtil;
import com.banque.util.ValidationUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * Espace client : SES comptes, virement, historique, coordonnées.
 * L'utilisateur vient toujours de la session, jamais d'un paramètre de l'adresse :
 * changer un numéro dans l'URL ne permet pas de voir les données d'un autre client.
 */
final class PagesClient extends Pages {

    @Override
    void enregistrer(Routeur routeur) {
        routeur.get("/client/comptes", Routeur.Acces.CLIENT, this::mesComptes);
        routeur.get("/client/virement", Routeur.Acces.CLIENT, r -> afficherVirement(r, null));
        routeur.post("/client/virement", Routeur.Acces.CLIENT, this::effectuerVirement);
        routeur.get("/client/historique", Routeur.Acces.CLIENT, this::historique);
        routeur.get("/client/coordonnees", Routeur.Acces.CLIENT, r -> afficherCoordonnees(r, null, null));
        routeur.post("/client/coordonnees", Routeur.Acces.CLIENT, this::enregistrerCoordonnees);
    }

    private void mesComptes(Requete r) throws IOException, RegleMetierException {
        Utilisateur u = r.utilisateur();
        Client fiche = clientService.maFiche(u);
        List<Compte> comptes = compteService.mesComptes(u);

        BigDecimal total = BigDecimal.ZERO;
        long actifs = 0;
        StringBuilder cartes = new StringBuilder("<div class=\"comptes-cartes\">");
        for (Compte c : comptes) {
            total = total.add(c.getSolde());
            if (c.getStatut() == com.banque.modele.StatutCompte.ACTIF) {
                actifs++;
            }
            // Couleur de la carte selon le type (et grisée si le compte est bloqué ou fermé)
            String classe = c.getStatut() == com.banque.modele.StatutCompte.ACTIF ? c.getType().name() : c.getStatut().name();
            cartes.append("<a class=\"carte-bancaire ").append(classe).append("\" href=\"/client/historique?compte=")
                    .append(c.getId()).append("\"><div class=\"haut\"><span>Compte ").append(Html.e(c.getType()).toLowerCase())
                    .append("</span><span>").append(Html.e(c.getStatut())).append("</span></div>")
                    .append("<div class=\"solde\">").append(Html.e(FormatUtil.montant(c.getSolde()))).append("</div>")
                    .append("<div class=\"numero\">").append(Html.e(c.getNumero())).append("</div>")
                    .append("<div class=\"bas\"><span>").append(Html.e(c.getTitulaires())).append("</span><span>")
                    .append(c.getType() == TypeCompte.EPARGNE ? "Taux " + Html.e(FormatUtil.pourcentage(c.getTauxInteret()))
                            : "Découvert " + Html.e(FormatUtil.montant(c.getDecouvertAutorise())))
                    .append("</span></div></a>");
        }
        cartes.append("</div>");

        StringBuilder html = new StringBuilder("<p class=\"resume\">Bonjour <b>").append(Html.e(fiche.getNomComplet()))
                .append("</b>, voici la situation de vos comptes.</p>")
                .append("<div class=\"cartes\">")
                .append("<div class=\"carte chiffre accent\"><span>Solde total</span><b>")
                .append(Html.e(FormatUtil.montant(total))).append("</b></div>")
                .append("<div class=\"carte chiffre\"><span>Comptes</span><b>").append(comptes.size())
                .append("</b></div><div class=\"carte chiffre\"><span>Comptes actifs</span><b>").append(actifs)
                .append("</b></div><div class=\"carte chiffre\"><span>Plafond journalier (par compte)</span><b>")
                .append(Html.e(FormatUtil.montant(OperationService.PLAFOND_JOURNALIER))).append("</b></div></div>")
                .append("<h2>Mes comptes</h2>")
                .append(comptes.isEmpty() ? "<p class=\"vide\">Vous n'avez aucun compte.</p>" : cartes.toString())
                .append("<p><a class=\"bouton\" href=\"/client/virement\">").append(Html.icone("virement"))
                .append("Effectuer un virement</a> <a class=\"bouton secondaire\" href=\"/client/historique\">")
                .append(Html.icone("historique")).append("Voir l'historique</a></p>");
        r.envoyerHtml(200, Html.page(r, "Mes comptes", html.toString()));
    }

    private void afficherVirement(Requete r, String erreur) throws IOException, RegleMetierException {
        List<Compte> comptes = compteService.mesComptes(r.utilisateur());
        StringBuilder soldes = new StringBuilder("<ul class=\"aide\">");
        for (Compte c : comptes) {
            soldes.append("<li>").append(Html.e(c.getNumero())).append(" : ").append(Html.e(FormatUtil.montant(c.getSolde())))
                    .append(" (découvert autorisé ").append(Html.e(FormatUtil.montant(c.getDecouvertAutorise())))
                    .append(", ").append(Html.e(c.getStatut())).append(")</li>");
        }
        soldes.append("</ul>");

        String contenu = (erreur == null ? "" : "<div class=\"message erreur\">" + Html.e(erreur) + "</div>")
                + "<div class=\"colonnes\"><form method=\"post\" action=\"/client/virement\" class=\"carte formulaire\""
                + " onsubmit=\"return confirm('Confirmer ce virement ?')\">"
                + Html.liste("Compte à débiter", "source", optionsComptes(comptes, null), r.param("source"))
                + Html.champ("N° du compte destinataire", "destination", r.param("destination"), "text",
                "required placeholder=\"ex. SOU-000013\"")
                + Html.champ("Montant (TND)", "montant", r.param("montant"), "text", "required placeholder=\"ex. 150,500\"")
                + Html.champ("Libellé (facultatif)", "libelle", r.param("libelle"), "text", "maxlength=\"150\"")
                + "<button>Effectuer le virement</button></form>"
                + "<div class=\"carte\"><h2>Vos comptes</h2>" + soldes + "</div></div>";
        r.envoyerHtml(200, Html.page(r, "Effectuer un virement", contenu));
    }

    private void effectuerVirement(Requete r) throws IOException, RegleMetierException {
        try {
            BigDecimal montant = ValidationUtil.lireMontant(r.param("montant"));
            if (!ValidationUtil.montantValide(montant)) {
                throw new RegleMetierException("Le montant doit être un nombre positif (3 décimales au plus), ex. 150,500.");
            }
            Operation op = operationService.effectuerVirement(r.utilisateur(), r.paramEntier("source"),
                    r.param("destination"), montant, r.param("libelle"));
            r.succes("Virement de " + FormatUtil.montant(op.getMontant()) + " effectué avec succès.");
            r.rediriger("/client/comptes");
        } catch (RegleMetierException e) {
            // La règle violée est expliquée et le formulaire est réaffiché avec la saisie
            afficherVirement(r, e.getMessage());
        }
    }

    private void historique(Requete r) throws IOException, RegleMetierException {
        r.envoyerHtml(200, Html.page(r, "Historique de mes opérations",
                VueOperations.filtresEtTableau(r, "/client/historique", compteService, operationService)));
    }

    private void afficherCoordonnees(Requete r, String erreur, Client saisie) throws IOException, RegleMetierException {
        Client fiche = clientService.maFiche(r.utilisateur());
        Client valeurs = saisie != null ? saisie : fiche;
        String contenu = (erreur == null ? "" : "<div class=\"message erreur\">" + Html.e(erreur) + "</div>")
                + "<form method=\"post\" action=\"/client/coordonnees\" class=\"carte formulaire\">"
                + "<p><b>" + Html.e(fiche.getNomComplet()) + "</b> — CIN " + Html.e(fiche.getCin())
                + " — né(e) le " + Html.e(FormatUtil.date(fiche.getDateNaissance())) + "</p>"
                + Html.champ("Email", "email", valeurs.getEmail(), "email", "required")
                + Html.champ("Téléphone (8 chiffres)", "telephone", valeurs.getTelephone(), "text",
                "required pattern=\"[0-9]{8}\"")
                + Html.champ("Adresse", "adresse", valeurs.getAdresse())
                + "<button>Enregistrer</button>"
                + "<p class=\"aide\">Pour modifier votre nom, votre CIN ou votre date de naissance, "
                + "adressez-vous à votre agence.</p></form>";
        r.envoyerHtml(200, Html.page(r, "Mes coordonnées", contenu));
    }

    private void enregistrerCoordonnees(Requete r) throws IOException, RegleMetierException {
        try {
            clientService.modifierMesCoordonnees(r.utilisateur(), r.param("email"), r.param("telephone"),
                    r.param("adresse"));
            r.succes("Vos coordonnées ont été mises à jour.");
            r.rediriger("/client/coordonnees");
        } catch (RegleMetierException e) {
            Client saisie = new Client();
            saisie.setEmail(r.param("email"));
            saisie.setTelephone(r.param("telephone"));
            saisie.setAdresse(r.param("adresse"));
            afficherCoordonnees(r, e.getMessage(), saisie);
        }
    }
}
