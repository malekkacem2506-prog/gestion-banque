package com.banque.service;

import com.banque.dao.UtilisateurDaoJdbc;
import com.banque.modele.Client;
import com.banque.modele.Utilisateur;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sécurité : authentification, injection SQL et stockage des mots de passe. */
@DisplayName("Sécurité — Authentification")
class SecuriteAuthentificationTest extends TestServiceBase {

    private static final String INJECTION = "' OR 1=1 --";

    private final AuthentificationService auth = new AuthentificationService();

    @Test
    @DisplayName("Connexion réussie avec le bon mot de passe")
    void connexionReussie() throws Exception {
        Client client = donnees.creerClient();
        Utilisateur cree = donnees.creerUtilisateur(client, "MonSecret1");

        Utilisateur connecte = auth.connecter(cree.getLogin(), "MonSecret1");

        assertEquals(cree.getId(), connecte.getId());
        assertEquals(client.getId(), connecte.getIdClient());
    }

    @Test
    @DisplayName("Mauvais mot de passe → « Identifiants incorrects »")
    void mauvaisMotDePasse() throws Exception {
        Utilisateur cree = donnees.creerUtilisateur(donnees.creerClient(), "MonSecret1");

        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> auth.connecter(cree.getLogin(), "monsecret1"));
        assertEquals(AuthentificationService.MESSAGE_ECHEC, e.getMessage());
    }

    @Test
    @DisplayName("Login inconnu → même message (on ne révèle pas quels logins existent)")
    void loginInconnu() {
        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> auth.connecter("utilisateur_inexistant", "MonSecret1"));
        assertEquals(AuthentificationService.MESSAGE_ECHEC, e.getMessage());
    }

    @Test
    @DisplayName("Injection SQL « ' OR 1=1 -- » dans le login ET le mot de passe → refusée")
    void injectionSqlDansLoginEtMotDePasse() {
        RegleMetierException e = assertThrows(RegleMetierException.class, () -> auth.connecter(INJECTION, INJECTION));
        assertEquals(AuthentificationService.MESSAGE_ECHEC, e.getMessage());
    }

    @Test
    @DisplayName("Injection SQL dans le mot de passe d'un login existant → refusée")
    void injectionSqlDansMotDePasse() throws Exception {
        Utilisateur cree = donnees.creerUtilisateur(donnees.creerClient(), "MonSecret1");

        assertThrows(RegleMetierException.class, () -> auth.connecter(cree.getLogin(), INJECTION));
        assertThrows(RegleMetierException.class, () -> auth.connecter("admin' --", "x"));
    }

    @Test
    @DisplayName("Champs vides refusés")
    void champsVides() {
        assertThrows(RegleMetierException.class, () -> auth.connecter("", ""));
        assertThrows(RegleMetierException.class, () -> auth.connecter("admin", "  "));
    }

    @Test
    @DisplayName("La table utilisateur ne contient que des hashs BCrypt, jamais de mot de passe lisible")
    void motsDePasseHachesEnBase() throws Exception {
        donnees.creerUtilisateur(donnees.creerClient(), "MonSecret1");
        List<Utilisateur> tous = new UtilisateurDaoJdbc().trouverTous();

        assertFalse(tous.isEmpty());
        for (Utilisateur u : tous) {
            String hash = u.getMotDePasseHash();
            assertTrue(hash.matches("^\\$2[aby]\\$\\d{2}\\$.{53}$"), "Hash BCrypt attendu pour " + u.getLogin());
            assertFalse(hash.contains("MonSecret1") || hash.contains("Client@123") || hash.contains("Admin@123"));
        }
    }

    @Test
    @DisplayName("Changer son mot de passe exige l'ancien et la confirmation")
    void changementDeMotDePasse() throws Exception {
        Utilisateur u = donnees.creerUtilisateur(donnees.creerClient(), "Ancien123");
        UtilisateurService service = new UtilisateurService();

        assertThrows(RegleMetierException.class, () -> service.changerMonMotDePasse(u, "faux", "Nouveau123", "Nouveau123"));
        assertThrows(RegleMetierException.class, () -> service.changerMonMotDePasse(u, "Ancien123", "Nouveau123", "Autre123"));
        assertThrows(RegleMetierException.class, () -> service.changerMonMotDePasse(u, "Ancien123", "court", "court"));
        service.changerMonMotDePasse(u, "Ancien123", "Nouveau123", "Nouveau123");

        assertThrows(RegleMetierException.class, () -> auth.connecter(u.getLogin(), "Ancien123"));
        assertEquals(u.getId(), auth.connecter(u.getLogin(), "Nouveau123").getId());
    }
}
