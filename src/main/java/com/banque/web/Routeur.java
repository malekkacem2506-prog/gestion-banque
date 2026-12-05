package com.banque.web;

import com.banque.modele.Utilisateur;
import com.banque.service.ErreurTechniqueException;
import com.banque.service.RegleMetierException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Associe chaque adresse (méthode + chemin) à l'action qui la traite, et <b>contrôle l'accès</b> :
 * les pages /admin/… sont réservées aux administrateurs, les pages /client/… aux clients.
 * Ce contrôle est fait ici, une seule fois, et non page par page : impossible de l'oublier.
 */
final class Routeur {

    /** Qui a le droit d'accéder à une page. */
    enum Acces { PUBLIC, CONNECTE, ADMIN, CLIENT }

    @FunctionalInterface
    interface Action {
        void traiter(Requete r) throws IOException, RegleMetierException;
    }

    private record Route(Acces acces, Action action) {
    }

    /** Seuls ces fichiers statiques peuvent être servis (pas de lecture de fichiers arbitraires). */
    private static final Map<String, String[]> FICHIERS_STATIQUES = Map.of(
            "/static/style.css", new String[]{"/web/style.css", "text/css; charset=utf-8"},
            "/static/tri.js", new String[]{"/web/tri.js", "text/javascript; charset=utf-8"},
            "/static/qr.png", new String[]{"/web/qr.png", "image/png"});

    private final Map<String, Route> routes = new HashMap<>();
    private final Sessions sessions = new Sessions();

    void get(String chemin, Acces acces, Action action) {
        routes.put("GET " + chemin, new Route(acces, action));
    }

    void post(String chemin, Acces acces, Action action) {
        routes.put("POST " + chemin, new Route(acces, action));
    }

    /** Point d'entrée de chaque requête HTTP. */
    void traiter(HttpExchange echange) {
        Requete r = null;
        try {
            if (FICHIERS_STATIQUES.containsKey(echange.getRequestURI().getPath())) {
                envoyerFichierStatique(echange);
                return;
            }
            r = new Requete(echange, sessions);
            Route route = routes.get(r.methode() + " " + r.chemin());
            if (route == null) {
                r.envoyerHtml(404, Html.page(r, "Page introuvable", "<p>Cette page n'existe pas. "
                        + "<a href=\"/\">Retour à l'accueil</a></p>"));
                return;
            }
            if (!autorise(route.acces(), r)) {
                return;
            }
            route.action().traiter(r);
        } catch (RegleMetierException e) {
            envoyerErreur(r, 400, "Opération refusée", e.getMessage());
        } catch (ErreurTechniqueException e) {
            envoyerErreur(r, 500, "Erreur technique", e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            envoyerErreur(r, 500, "Erreur", "Une erreur inattendue s'est produite.");
        } finally {
            echange.close();
        }
    }

    /** Vérifie les droits ; redirige vers la connexion ou affiche « accès interdit » si besoin. */
    private boolean autorise(Acces acces, Requete r) throws IOException {
        Utilisateur u = r.utilisateur();
        if (acces == Acces.PUBLIC) {
            return true;
        }
        if (u == null) {
            r.rediriger("/connexion");
            return false;
        }
        boolean ok = acces == Acces.CONNECTE
                || (acces == Acces.ADMIN && u.estAdmin())
                || (acces == Acces.CLIENT && !u.estAdmin());
        if (!ok) {
            r.envoyerHtml(403, Html.page(r, "Accès interdit",
                    "<p>Vous n'avez pas le droit d'accéder à cette page. <a href=\"/\">Retour à l'accueil</a></p>"));
        }
        return ok;
    }

    private void envoyerErreur(Requete r, int code, String titre, String message) {
        if (r == null) {
            return;
        }
        try {
            r.envoyerHtml(code, Html.page(r, titre, "<div class=\"message erreur\">" + Html.e(message)
                    + "</div><p><a href=\"javascript:history.back()\">Retour</a></p>"));
        } catch (IOException | RuntimeException ignore) {
            // la réponse était peut-être déjà partie : rien de plus à faire
        }
    }

    private void envoyerFichierStatique(HttpExchange echange) throws IOException {
        String[] fichier = FICHIERS_STATIQUES.get(echange.getRequestURI().getPath());
        try (InputStream entree = Routeur.class.getResourceAsStream(fichier[0])) {
            byte[] contenu = entree.readAllBytes();
            echange.getResponseHeaders().set("Content-Type", fichier[1]);
            echange.sendResponseHeaders(200, contenu.length);
            echange.getResponseBody().write(contenu);
        }
    }
}
