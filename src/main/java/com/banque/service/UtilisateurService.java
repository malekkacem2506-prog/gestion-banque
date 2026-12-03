package com.banque.service;

import com.banque.dao.ClientDao;
import com.banque.dao.ClientDaoJdbc;
import com.banque.dao.UtilisateurDao;
import com.banque.dao.UtilisateurDaoJdbc;
import com.banque.modele.Role;
import com.banque.modele.Utilisateur;
import com.banque.util.MotDePasseUtil;
import com.banque.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

/** Gestion des comptes de connexion (administrateur) et changement de mot de passe (tous). */
public class UtilisateurService {

    static final int LONGUEUR_MIN_MOT_DE_PASSE = 6;

    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();
    private final ClientDao clientDao = new ClientDaoJdbc();

    public List<Utilisateur> lister() {
        try {
            return utilisateurDao.trouverTous();
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Crée un utilisateur ; le mot de passe est haché avant d'être enregistré. */
    public void creer(String login, String motDePasse, Role role, Integer idClient) throws RegleMetierException {
        validerIdentifiants(login, motDePasse);
        try {
            if (utilisateurDao.trouverParLogin(login.trim()) != null) {
                throw new RegleMetierException("Le login « " + login.trim() + " » est déjà utilisé.");
            }
            verifierCoherence(0, role, idClient);
            utilisateurDao.ajouter(new Utilisateur(login.trim(), MotDePasseUtil.hacher(motDePasse), role, idClient));
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Modifie le login, le rôle et le client associé (pas le mot de passe). */
    public void modifier(Utilisateur acteur, Utilisateur utilisateur) throws RegleMetierException {
        if (!ValidationUtil.loginValide(utilisateur.getLogin())) {
            throw new RegleMetierException("Le login doit contenir 3 à 50 caractères (lettres, chiffres, . _ -).");
        }
        try {
            Utilisateur avant = charger(utilisateur.getId());
            Utilisateur memeLogin = utilisateurDao.trouverParLogin(utilisateur.getLogin());
            if (memeLogin != null && memeLogin.getId() != utilisateur.getId()) {
                throw new RegleMetierException("Le login « " + utilisateur.getLogin() + " » est déjà utilisé.");
            }
            if (avant.estAdmin() && !utilisateur.estAdmin()) {
                if (acteur != null && acteur.getId() == avant.getId()) {
                    throw new RegleMetierException("Vous ne pouvez pas retirer vos propres droits d'administrateur.");
                }
                if (utilisateurDao.compterAdministrateurs() <= 1) {
                    throw new RegleMetierException("Il doit rester au moins un administrateur.");
                }
            }
            verifierCoherence(utilisateur.getId(), utilisateur.getRole(), utilisateur.getIdClient());
            utilisateurDao.modifier(utilisateur);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** L'administrateur définit un nouveau mot de passe (client qui a oublié le sien). */
    public void reinitialiserMotDePasse(int idUtilisateur, String nouveauMotDePasse) throws RegleMetierException {
        validerMotDePasse(nouveauMotDePasse);
        try {
            charger(idUtilisateur);
            utilisateurDao.modifierMotDePasse(idUtilisateur, MotDePasseUtil.hacher(nouveauMotDePasse));
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** L'utilisateur connecté change son propre mot de passe (l'ancien est exigé). */
    public void changerMonMotDePasse(Utilisateur acteur, String ancien, String nouveau, String confirmation)
            throws RegleMetierException {
        try {
            Utilisateur enBase = charger(acteur.getId());
            if (!MotDePasseUtil.verifier(ancien, enBase.getMotDePasseHash())) {
                throw new RegleMetierException("L'ancien mot de passe est incorrect.");
            }
            validerMotDePasse(nouveau);
            if (!nouveau.equals(confirmation)) {
                throw new RegleMetierException("La confirmation ne correspond pas au nouveau mot de passe.");
            }
            String hash = MotDePasseUtil.hacher(nouveau);
            utilisateurDao.modifierMotDePasse(acteur.getId(), hash);
            acteur.setMotDePasseHash(hash);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void supprimer(Utilisateur acteur, int idUtilisateur) throws RegleMetierException {
        try {
            Utilisateur cible = charger(idUtilisateur);
            if (acteur != null && acteur.getId() == idUtilisateur) {
                throw new RegleMetierException("Vous ne pouvez pas supprimer votre propre compte.");
            }
            if (cible.estAdmin() && utilisateurDao.compterAdministrateurs() <= 1) {
                throw new RegleMetierException("Il doit rester au moins un administrateur.");
            }
            utilisateurDao.supprimer(idUtilisateur);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    // ----------------------------------------------------------------------

    static void validerIdentifiants(String login, String motDePasse) throws RegleMetierException {
        if (!ValidationUtil.loginValide(login == null ? null : login.trim())) {
            throw new RegleMetierException("Le login doit contenir 3 à 50 caractères (lettres, chiffres, . _ -).");
        }
        validerMotDePasse(motDePasse);
    }

    static void validerMotDePasse(String motDePasse) throws RegleMetierException {
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new RegleMetierException("Le mot de passe doit contenir au moins "
                    + LONGUEUR_MIN_MOT_DE_PASSE + " caractères.");
        }
    }

    /**
     * ADMIN → aucun client associé ; CLIENT → un client existant, qui n'a pas déjà un autre accès.
     * (Cette règle ne peut pas être un CHECK MySQL, voir creation_base.sql.)
     */
    private void verifierCoherence(int idUtilisateur, Role role, Integer idClient)
            throws SQLException, RegleMetierException {
        if (role == null) {
            throw new RegleMetierException("Veuillez choisir un rôle.");
        }
        if (role == Role.ADMIN && idClient != null) {
            throw new RegleMetierException("Un administrateur ne doit pas être associé à un client.");
        }
        if (role == Role.CLIENT) {
            if (idClient == null || clientDao.trouverParId(idClient) == null) {
                throw new RegleMetierException("Un utilisateur CLIENT doit être associé à une fiche client.");
            }
            Utilisateur existant = utilisateurDao.trouverParClient(idClient);
            if (existant != null && existant.getId() != idUtilisateur) {
                throw new RegleMetierException("Ce client possède déjà un accès (login « " + existant.getLogin() + " »).");
            }
        }
    }

    private Utilisateur charger(int idUtilisateur) throws SQLException, RegleMetierException {
        Utilisateur u = utilisateurDao.trouverParId(idUtilisateur);
        if (u == null) {
            throw new RegleMetierException("Utilisateur introuvable.");
        }
        return u;
    }
}
