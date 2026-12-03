package com.banque.service;

import com.banque.dao.UtilisateurDao;
import com.banque.dao.UtilisateurDaoJdbc;
import com.banque.modele.Utilisateur;
import com.banque.util.MotDePasseUtil;
import com.banque.util.ValidationUtil;

import java.sql.SQLException;

/**
 * Connexion à l'application.
 *
 * <p>Deux protections :</p>
 * <ul>
 *   <li>le login est cherché avec une requête préparée (pas d'injection SQL possible) ;</li>
 *   <li>le mot de passe est comparé au hash BCrypt, jamais à un texte en clair.</li>
 * </ul>
 * <p>Le même message « Identifiants incorrects » est renvoyé si le login n'existe pas ou si le
 * mot de passe est faux : un attaquant ne peut pas deviner quels logins existent.</p>
 */
public class AuthentificationService {

    static final String MESSAGE_ECHEC = "Identifiants incorrects.";

    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();

    /**
     * @return l'utilisateur connecté (son rôle indique quelle fenêtre ouvrir)
     * @throws RegleMetierException si les identifiants sont vides ou incorrects
     */
    public Utilisateur connecter(String login, String motDePasse) throws RegleMetierException {
        if (ValidationUtil.estVide(login) || ValidationUtil.estVide(motDePasse)) {
            throw new RegleMetierException("Veuillez saisir votre login et votre mot de passe.");
        }
        try {
            Utilisateur utilisateur = utilisateurDao.trouverParLogin(login.trim());
            if (utilisateur == null || !MotDePasseUtil.verifier(motDePasse, utilisateur.getMotDePasseHash())) {
                throw new RegleMetierException(MESSAGE_ECHEC);
            }
            return utilisateur;
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }
}
