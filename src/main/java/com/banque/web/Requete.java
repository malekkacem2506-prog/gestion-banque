package com.banque.web;

import com.banque.modele.Utilisateur;
import com.banque.service.RegleMetierException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Une requête HTTP reçue par le serveur, avec des méthodes simples pour lire les paramètres,
 * connaître l'utilisateur connecté et répondre (page HTML ou redirection).
 */
final class Requete {

    private final HttpExchange echange;
    private final Sessions sessions;
    private final Map<String, List<String>> parametres = new HashMap<>();
    private String idSession;
    private Sessions.Session session;

    Requete(HttpExchange echange, Sessions sessions) throws IOException {
        this.echange = echange;
        this.sessions = sessions;
        lireParametres(echange.getRequestURI().getRawQuery());
        if ("POST".equals(methode())) {
            String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            lireParametres(corps);
        }
        idSession = lireCookie(Sessions.NOM_COOKIE);
        session = sessions.trouver(idSession);
    }

    // ------------------------------------------------------------------ lecture

    String methode() {
        return echange.getRequestMethod();
    }

    String chemin() {
        return echange.getRequestURI().getPath();
    }

    /** Valeur d'un paramètre (formulaire ou URL), ou "" s'il est absent. */
    String param(String nom) {
        List<String> valeurs = parametres.get(nom);
        return valeurs == null || valeurs.isEmpty() ? "" : valeurs.get(0);
    }

    /** Toutes les valeurs d'un paramètre (liste à choix multiples). */
    List<String> params(String nom) {
        return parametres.getOrDefault(nom, List.of());
    }

    /** Paramètre entier obligatoire. */
    int paramEntier(String nom) throws RegleMetierException {
        try {
            return Integer.parseInt(param(nom).trim());
        } catch (NumberFormatException e) {
            throw new RegleMetierException("Paramètre « " + nom + " » invalide.");
        }
    }

    /** Paramètre entier facultatif : null s'il est vide. */
    Integer paramEntierOuNull(String nom) throws RegleMetierException {
        return param(nom).isBlank() ? null : paramEntier(nom);
    }

    Utilisateur utilisateur() {
        return session == null ? null : session.utilisateur;
    }

    /** Lit et efface le message « flash » de la session (affiché une seule fois). */
    String[] prendreMessage() {
        if (session == null || session.message == null) {
            return null;
        }
        String[] message = {session.messageType, session.message};
        session.message = null;
        session.messageType = null;
        return message;
    }

    // ------------------------------------------------------------------ session

    /** Ouvre une session après une connexion réussie : un NOUVEL identifiant est toujours créé. */
    void ouvrirSession(Utilisateur utilisateur) {
        sessions.supprimer(idSession);
        idSession = sessions.creer(utilisateur);
        session = sessions.trouver(idSession);
        // HttpOnly : le JavaScript ne peut pas lire le cookie (protection contre le vol de session par XSS).
        // SameSite=Strict : le cookie n'est pas envoyé par un autre site (protection contre le CSRF).
        echange.getResponseHeaders().add("Set-Cookie",
                Sessions.NOM_COOKIE + "=" + idSession + "; Path=/; HttpOnly; SameSite=Strict");
    }

    void fermerSession() {
        sessions.supprimer(idSession);
        session = null;
        echange.getResponseHeaders().add("Set-Cookie",
                Sessions.NOM_COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
    }

    /** Message à afficher en haut de la prochaine page (après une redirection). */
    void message(String type, String texte) {
        if (session != null) {
            session.messageType = type;
            session.message = texte;
        }
    }

    void succes(String texte) {
        message("succes", texte);
    }

    void erreur(String texte) {
        message("erreur", texte);
    }

    // ------------------------------------------------------------------ réponses

    void envoyerHtml(int code, String html) throws IOException {
        envoyer(code, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    void envoyer(int code, String typeContenu, byte[] contenu) throws IOException {
        var entetes = echange.getResponseHeaders();
        entetes.set("Content-Type", typeContenu);
        entetes.set("X-Content-Type-Options", "nosniff");
        entetes.set("X-Frame-Options", "DENY");                   // la page ne peut pas être intégrée ailleurs
        entetes.set("Cache-Control", "no-store");                 // pas de données bancaires dans le cache
        echange.sendResponseHeaders(code, contenu.length);
        try (OutputStream sortie = echange.getResponseBody()) {
            sortie.write(contenu);
        }
    }

    /**
     * Redirection (code 303) : après un formulaire POST réussi, on redirige vers une page GET.
     * Ainsi, actualiser la page ne renvoie pas le formulaire (pas de double virement).
     */
    void rediriger(String adresse) throws IOException {
        echange.getResponseHeaders().set("Location", adresse);
        echange.sendResponseHeaders(303, -1);
        echange.close();
    }

    // ------------------------------------------------------------------ outils internes

    private void lireParametres(String texte) {
        if (texte == null || texte.isEmpty()) {
            return;
        }
        for (String paire : texte.split("&")) {
            int egal = paire.indexOf('=');
            String nom = URLDecoder.decode(egal < 0 ? paire : paire.substring(0, egal), StandardCharsets.UTF_8);
            String valeur = egal < 0 ? "" : URLDecoder.decode(paire.substring(egal + 1), StandardCharsets.UTF_8);
            parametres.computeIfAbsent(nom, k -> new ArrayList<>()).add(valeur);
        }
    }

    private String lireCookie(String nom) {
        List<String> entetes = echange.getRequestHeaders().get("Cookie");
        if (entetes == null) {
            return null;
        }
        for (String entete : entetes) {
            for (String cookie : entete.split(";")) {
                String[] morceaux = cookie.trim().split("=", 2);
                if (morceaux.length == 2 && morceaux[0].equals(nom)) {
                    return morceaux[1];
                }
            }
        }
        return null;
    }

    /** Adresse de la page actuelle, avec ses paramètres d'URL. */
    String adresseActuelle() {
        URI uri = echange.getRequestURI();
        return uri.getRawQuery() == null ? uri.getPath() : uri.getPath() + "?" + uri.getRawQuery();
    }
}
