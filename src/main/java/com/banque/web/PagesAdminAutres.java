package com.banque.web;

import com.banque.modele.Agence;
import com.banque.modele.Client;
import com.banque.modele.Role;
import com.banque.modele.Statistiques;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import com.banque.service.RegleMetierException;
import com.banque.service.StatistiqueService;
import com.banque.util.FormatUtil;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Administration : opérations, agences, utilisateurs et statistiques. */
final class PagesAdminAutres extends Pages {

    private final StatistiqueService statistiqueService = new StatistiqueService();

    @Override
    void enregistrer(Routeur routeur) {
        routeur.get("/admin/operations", Routeur.Acces.ADMIN, r -> r.envoyerHtml(200, Html.page(r, "Toutes les opérations",
                VueOperations.filtresEtTableau(r, "/admin/operations", compteService, operationService))));
        routeur.get("/admin/agences", Routeur.Acces.ADMIN, r -> agences(r, null, null));
        routeur.post("/admin/agences/enregistrer", Routeur.Acces.ADMIN, this::enregistrerAgence);
        routeur.post("/admin/agences/supprimer", Routeur.Acces.ADMIN, this::supprimerAgence);
        routeur.get("/admin/utilisateurs", Routeur.Acces.ADMIN, r -> utilisateurs(r, null));
        routeur.post("/admin/utilisateurs/enregistrer", Routeur.Acces.ADMIN, this::enregistrerUtilisateur);
        routeur.post("/admin/utilisateurs/motdepasse", Routeur.Acces.ADMIN, this::reinitialiserMotDePasse);
        routeur.post("/admin/utilisateurs/supprimer", Routeur.Acces.ADMIN, this::supprimerUtilisateur);
        routeur.get("/admin/statistiques", Routeur.Acces.ADMIN, this::statistiques);
    }

    // =====================================================================
    //  Agences
    // =====================================================================

    /** Liste + formulaire (création, ou modification si ?modifier=id). */
    private void agences(Requete r, Agence saisie, String erreur) throws IOException, RegleMetierException {
        List<Agence> agences = agenceService.lister();
        Agence enCours = saisie;
        Integer idModifie = r.paramEntierOuNull("modifier");
        if (enCours == null && idModifie != null) {
            enCours = agences.stream().filter(a -> a.getId() == idModifie).findFirst().orElse(null);
        }
        if (enCours == null) {
            enCours = new Agence();
        }

        StringBuilder html = new StringBuilder();
        if (erreur != null) {
            html.append("<div class=\"message erreur\">").append(Html.e(erreur)).append("</div>");
        }
        html.append("<form method=\"post\" action=\"/admin/agences/enregistrer\" class=\"carte filtres\">")
                .append("<input type=\"hidden\" name=\"id\" value=\"").append(enCours.getId() == 0 ? "" : enCours.getId()).append("\">")
                .append("<b>").append(enCours.getId() == 0 ? "Nouvelle agence" : "Modifier l'agence").append("</b>")
                .append(Html.champ("Code", "code", enCours.getCode(), "text", "required maxlength=\"10\" size=\"8\""))
                .append(Html.champ("Nom", "nom", enCours.getNom(), "text", "required"))
                .append(Html.champ("Ville", "ville", enCours.getVille(), "text", "required"))
                .append("<button>Enregistrer</button>")
                .append(enCours.getId() == 0 ? "" : " <a class=\"bouton secondaire\" href=\"/admin/agences\">Annuler</a>")
                .append("</form>")
                .append(Html.debutTableau("Code", "Nom", "Ville", "Actions"));
        for (Agence a : agences) {
            html.append("<tr>").append(Html.td(a.getCode())).append(Html.td(a.getNom())).append(Html.td(a.getVille()))
                    .append("<td class=\"actions\"><a class=\"bouton petit secondaire\" href=\"/admin/agences?modifier=")
                    .append(a.getId()).append("\">Modifier</a>")
                    .append(Html.boutonAction("/admin/agences/supprimer", champ("id", a.getId()), "Supprimer",
                            "Supprimer l'agence " + a.getNom() + " ?", "petit danger"))
                    .append("</td></tr>");
        }
        html.append(Html.finTableau(agences.size(), "Aucune agence."));
        r.envoyerHtml(200, Html.page(r, "Agences", html.toString()));
    }

    private void enregistrerAgence(Requete r) throws IOException, RegleMetierException {
        Integer id = r.paramEntierOuNull("id");
        Agence a = new Agence(id == null ? 0 : id, r.param("code"), r.param("nom"), r.param("ville"));
        try {
            if (id == null) {
                agenceService.ajouter(a);
            } else {
                agenceService.modifier(a);
            }
            r.succes("Agence " + a.getCode() + " enregistrée.");
            r.rediriger("/admin/agences");
        } catch (RegleMetierException e) {
            agences(r, a, e.getMessage());
        }
    }

    private void supprimerAgence(Requete r) throws IOException, RegleMetierException {
        try {
            agenceService.supprimer(r.paramEntier("id"));
            r.succes("Agence supprimée.");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/agences");
    }

    // =====================================================================
    //  Utilisateurs
    // =====================================================================

    private void utilisateurs(Requete r, String erreur) throws IOException, RegleMetierException {
        List<Utilisateur> utilisateurs = utilisateurService.lister();
        Map<Integer, Client> clients = new HashMap<>();
        for (Client c : clientService.lister()) {
            clients.put(c.getId(), c);
        }
        Integer idModifie = r.paramEntierOuNull("modifier");
        Utilisateur enCours = idModifie == null ? null
                : utilisateurs.stream().filter(u -> u.getId() == idModifie).findFirst().orElse(null);

        StringBuilder html = new StringBuilder();
        if (erreur != null) {
            html.append("<div class=\"message erreur\">").append(Html.e(erreur)).append("</div>");
        }
        html.append("<form method=\"post\" action=\"/admin/utilisateurs/enregistrer\" class=\"carte filtres\">")
                .append("<input type=\"hidden\" name=\"id\" value=\"").append(enCours == null ? "" : enCours.getId()).append("\">")
                .append("<b>").append(enCours == null ? "Nouvel utilisateur" : "Modifier " + Html.e(enCours.getLogin())).append("</b>")
                .append(Html.champ("Login", "login", enCours == null ? r.param("login") : enCours.getLogin(), "text", "required"));
        if (enCours == null) {
            html.append(Html.champ("Mot de passe (6 car. min.)", "motDePasse", "", "password", "required minlength=\"6\""));
        }
        html.append(Html.liste("Rôle", "role", options(Role.values(), null),
                        enCours == null ? (r.param("role").isEmpty() ? "CLIENT" : r.param("role")) : enCours.getRole().name()))
                .append(Html.liste("Client associé", "client", optionsClients("(aucun — administrateur)"),
                        enCours == null ? r.param("client") : enCours.getIdClient() == null ? "" : "" + enCours.getIdClient()))
                .append("<button>Enregistrer</button>")
                .append(enCours == null ? "" : " <a class=\"bouton secondaire\" href=\"/admin/utilisateurs\">Annuler</a>")
                .append("</form>")
                .append("<p class=\"aide\">Les mots de passe ne sont jamais enregistrés : seule leur empreinte BCrypt "
                        + "(avec un sel aléatoire) est stockée, comme le montre la dernière colonne.</p>")
                .append(Html.debutTableau("Login", "Rôle", "Client associé", "Hash du mot de passe (BCrypt)", "Actions"));
        for (Utilisateur u : utilisateurs) {
            Client c = u.getIdClient() == null ? null : clients.get(u.getIdClient());
            html.append("<tr>").append(Html.td(u.getLogin())).append(Html.td(u.getRole()))
                    .append(Html.td(c == null ? "" : c.getNomComplet()))
                    .append("<td class=\"hash\">").append(Html.e(u.getMotDePasseHash())).append("</td>")
                    .append("<td class=\"actions\"><a class=\"bouton petit secondaire\" href=\"/admin/utilisateurs?modifier=")
                    .append(u.getId()).append("\">Modifier</a>")
                    .append("<form method=\"post\" action=\"/admin/utilisateurs/motdepasse\" class=\"en-ligne\">")
                    .append("<input type=\"hidden\" name=\"id\" value=\"").append(u.getId()).append("\">")
                    .append("<input type=\"password\" name=\"motDePasse\" placeholder=\"nouveau mot de passe\" size=\"14\" required>")
                    .append("<button class=\"petit secondaire\">Réinitialiser</button></form>")
                    .append(Html.boutonAction("/admin/utilisateurs/supprimer", champ("id", u.getId()), "Supprimer",
                            "Supprimer l'utilisateur " + u.getLogin() + " ?", "petit danger"))
                    .append("</td></tr>");
        }
        html.append(Html.finTableau(utilisateurs.size(), "Aucun utilisateur."));
        r.envoyerHtml(200, Html.page(r, "Utilisateurs", html.toString()));
    }

    private void enregistrerUtilisateur(Requete r) throws IOException, RegleMetierException {
        try {
            Integer id = r.paramEntierOuNull("id");
            Role role = enumOuNull(Role.class, r.param("role"));
            Integer idClient = r.paramEntierOuNull("client");
            if (id == null) {
                utilisateurService.creer(r.param("login"), r.param("motDePasse"), role, idClient);
            } else {
                Utilisateur u = new Utilisateur(r.param("login").trim(), null, role, idClient);
                u.setId(id);
                utilisateurService.modifier(r.utilisateur(), u);
            }
            r.succes("Utilisateur " + r.param("login").trim() + " enregistré.");
            r.rediriger("/admin/utilisateurs");
        } catch (RegleMetierException e) {
            utilisateurs(r, e.getMessage());
        }
    }

    private void reinitialiserMotDePasse(Requete r) throws IOException, RegleMetierException {
        try {
            utilisateurService.reinitialiserMotDePasse(r.paramEntier("id"), r.param("motDePasse"));
            r.succes("Mot de passe réinitialisé.");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/utilisateurs");
    }

    private void supprimerUtilisateur(Requete r) throws IOException, RegleMetierException {
        try {
            utilisateurService.supprimer(r.utilisateur(), r.paramEntier("id"));
            r.succes("Utilisateur supprimé.");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/utilisateurs");
    }

    // =====================================================================
    //  Statistiques
    // =====================================================================

    private void statistiques(Requete r) throws IOException {
        Statistiques s = statistiqueService.calculer();
        StringBuilder html = new StringBuilder("<div class=\"cartes\">")
                .append(carte("Encours total", FormatUtil.montant(s.getEncoursTotal())).replace("carte chiffre", "carte chiffre accent"))
                .append(carte("Clients", String.valueOf(s.getNombreClients())))
                .append(carte("Agences", String.valueOf(s.getNombreAgences())))
                .append(carte("Comptes", String.valueOf(s.getNombreComptes())))
                .append(carte("Actifs / bloqués / fermés", s.getComptesParStatut().get(StatutCompte.ACTIF) + " / "
                        + s.getComptesParStatut().get(StatutCompte.BLOQUE) + " / " + s.getComptesParStatut().get(StatutCompte.FERME)))
                .append(carte("Encours comptes courants", FormatUtil.montant(s.getEncoursParType().get(TypeCompte.COURANT))))
                .append(carte("Encours comptes épargne", FormatUtil.montant(s.getEncoursParType().get(TypeCompte.EPARGNE))))
                .append("</div><h2>Opérations par type</h2>")
                .append(Html.debutTableau("Type d'opération", "Nombre", "Montant total (TND)"));
        for (TypeOperation t : TypeOperation.values()) {
            html.append("<tr>").append(Html.td(t)).append("<td class=\"nombre\">")
                    .append(s.getNombreOperationsParType().get(t)).append("</td>")
                    .append(Html.tdMontant(s.getMontantOperationsParType().get(t))).append("</tr>");
        }
        html.append(Html.finTableau(1, ""));
        r.envoyerHtml(200, Html.page(r, "Statistiques", html.toString()));
    }

    private static String carte(String titre, String valeur) {
        return "<div class=\"carte chiffre\"><span>" + Html.e(titre) + "</span><b>" + Html.e(valeur) + "</b></div>";
    }
}
