package com.banque.web;

import com.banque.modele.Utilisateur;
import com.banque.service.AuthentificationService;
import com.banque.service.RegleMetierException;

import java.io.IOException;

/** Connexion, déconnexion et changement de mot de passe (pages communes aux deux rôles). */
final class PagesConnexion extends Pages {

    private final AuthentificationService authentification = new AuthentificationService();

    @Override
    void enregistrer(Routeur routeur) {
        routeur.get("/", Routeur.Acces.PUBLIC, this::accueil);
        routeur.get("/connexion", Routeur.Acces.PUBLIC, r -> afficherConnexion(r, "", null));
        routeur.post("/connexion", Routeur.Acces.PUBLIC, this::connecter);
        routeur.post("/deconnexion", Routeur.Acces.PUBLIC, this::deconnecter);
        routeur.get("/mot-de-passe", Routeur.Acces.CONNECTE, r -> afficherMotDePasse(r, null));
        routeur.post("/mot-de-passe", Routeur.Acces.CONNECTE, this::changerMotDePasse);
    }

    /** La page d'accueil dépend du rôle de la personne connectée. */
    private void accueil(Requete r) throws IOException {
        Utilisateur u = r.utilisateur();
        r.rediriger(u == null ? "/connexion" : u.estAdmin() ? "/admin/clients" : "/client/comptes");
    }

    private void afficherConnexion(Requete r, String login, String erreur) throws IOException {
        if (r.utilisateur() != null) {
            r.rediriger("/");
            return;
        }
        // Le login ressaisi est échappé par Html.champ : même « <script> » s'affiche comme du texte.
        String contenu = "<form method=\"post\" action=\"/connexion\" class=\"carte connexion\">"
                + "<p class=\"sous-titre\">Espace sécurisé</p>"
                + (erreur == null ? "" : "<div class=\"message erreur\">" + Html.e(erreur) + "</div>")
                + Html.champ("Login", "login", login, "text", "required autofocus autocomplete=\"username\"")
                + Html.champ("Mot de passe", "motDePasse", "", "password", "required autocomplete=\"current-password\"")
                + "<button>Se connecter</button></form>";
        r.envoyerHtml(200, Html.page(r, "Gestion d'une Banque", contenu));
    }

    private void connecter(Requete r) throws IOException {
        try {
            Utilisateur u = authentification.connecter(r.param("login"), r.param("motDePasse"));
            r.ouvrirSession(u);
            r.rediriger("/");
        } catch (RegleMetierException e) {
            // Même message pour un login inconnu, un mauvais mot de passe ou « ' OR 1=1 -- »
            afficherConnexion(r, r.param("login"), e.getMessage());
        }
    }

    private void deconnecter(Requete r) throws IOException {
        r.fermerSession();
        r.rediriger("/connexion");
    }

    private void afficherMotDePasse(Requete r, String erreur) throws IOException {
        String contenu = (erreur == null ? "" : "<div class=\"message erreur\">" + Html.e(erreur) + "</div>")
                + "<form method=\"post\" action=\"/mot-de-passe\" class=\"carte formulaire\">"
                + Html.champ("Mot de passe actuel", "ancien", "", "password", "required")
                + Html.champ("Nouveau mot de passe (6 caractères min.)", "nouveau", "", "password", "required minlength=\"6\"")
                + Html.champ("Confirmation", "confirmation", "", "password", "required")
                + "<button>Changer mon mot de passe</button></form>";
        r.envoyerHtml(200, Html.page(r, "Changer mon mot de passe", contenu));
    }

    private void changerMotDePasse(Requete r) throws IOException {
        try {
            utilisateurService.changerMonMotDePasse(r.utilisateur(), r.param("ancien"), r.param("nouveau"),
                    r.param("confirmation"));
            r.succes("Votre mot de passe a été modifié.");
            r.rediriger("/");
        } catch (RegleMetierException e) {
            afficherMotDePasse(r, e.getMessage());
        }
    }
}
