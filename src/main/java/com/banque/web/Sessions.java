package com.banque.web;

import com.banque.modele.Utilisateur;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sessions des utilisateurs connectés.
 *
 * <p>Le web est « sans mémoire » : chaque page est une requête indépendante. Après la connexion,
 * le serveur crée une <b>session</b> (qui est connecté) et envoie au navigateur un identifiant
 * aléatoire dans un cookie. Le navigateur renvoie ce cookie à chaque requête, ce qui permet de
 * retrouver l'utilisateur.</p>
 *
 * <p>L'identifiant est tiré avec {@link SecureRandom} (256 bits) : impossible à deviner.
 * Une session inactive pendant 30 minutes expire.</p>
 */
final class Sessions {

    static final String NOM_COOKIE = "SESSION_BANQUE";
    private static final Duration DUREE_INACTIVITE = Duration.ofMinutes(30);
    private static final SecureRandom ALEATOIRE = new SecureRandom();

    /** Données d'une session : l'utilisateur et un éventuel message à afficher sur la page suivante. */
    static final class Session {
        final Utilisateur utilisateur;
        Instant derniereActivite = Instant.now();
        String messageType;      // "succes" ou "erreur"
        String message;

        Session(Utilisateur utilisateur) {
            this.utilisateur = utilisateur;
        }
    }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    /** Crée une session pour l'utilisateur qui vient de se connecter et retourne son identifiant. */
    String creer(Utilisateur utilisateur) {
        byte[] octets = new byte[32];
        ALEATOIRE.nextBytes(octets);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
        sessions.put(id, new Session(utilisateur));
        return id;
    }

    /** Retrouve une session valide (et prolonge sa durée de vie), ou null. */
    Session trouver(String id) {
        if (id == null) {
            return null;
        }
        Session session = sessions.get(id);
        if (session == null) {
            return null;
        }
        if (session.derniereActivite.plus(DUREE_INACTIVITE).isBefore(Instant.now())) {
            sessions.remove(id);
            return null;
        }
        session.derniereActivite = Instant.now();
        return session;
    }

    void supprimer(String id) {
        if (id != null) {
            sessions.remove(id);
        }
    }
}
