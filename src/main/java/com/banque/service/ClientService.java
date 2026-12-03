package com.banque.service;

import com.banque.dao.ClientDao;
import com.banque.dao.ClientDaoJdbc;
import com.banque.dao.TitulaireCompteDao;
import com.banque.dao.TitulaireCompteDaoJdbc;
import com.banque.dao.UtilisateurDao;
import com.banque.dao.UtilisateurDaoJdbc;
import com.banque.modele.Client;
import com.banque.modele.Role;
import com.banque.modele.Utilisateur;
import com.banque.util.MotDePasseUtil;
import com.banque.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Gestion des clients : CRUD (administrateur) et modification de ses coordonnées (client). */
public class ClientService {

    /** Âge minimum pour ouvrir un compte. */
    private static final int AGE_MINIMUM = 18;

    private final ClientDao clientDao = new ClientDaoJdbc();
    private final TitulaireCompteDao titulaireDao = new TitulaireCompteDaoJdbc();
    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();

    public List<Client> lister() {
        try {
            return clientDao.trouverTous();
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Recherche par nom, prénom, CIN ou email ; mot-clé vide = tous les clients. */
    public List<Client> rechercher(String motCle) {
        if (ValidationUtil.estVide(motCle)) {
            return lister();
        }
        try {
            return clientDao.rechercher(motCle);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public Client trouverParId(int idClient) {
        try {
            return clientDao.trouverParId(idClient);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /**
     * Crée un client, et optionnellement son accès à l'application (login + mot de passe).
     * Les deux insertions sont faites dans une transaction : pas de client sans l'accès demandé.
     *
     * @param login      null ou vide pour ne pas créer d'accès
     */
    public void ajouter(Client client, String login, String motDePasse) throws RegleMetierException {
        valider(client);
        boolean avecAcces = !ValidationUtil.estVide(login);
        try {
            verifierUnicite(client);
            if (avecAcces) {
                UtilisateurService.validerIdentifiants(login, motDePasse);
                if (utilisateurDao.trouverParLogin(login.trim()) != null) {
                    throw new RegleMetierException("Le login « " + login.trim() + " » est déjà utilisé.");
                }
            }
            Transaction.executer(() -> {
                clientDao.ajouter(client);
                if (avecAcces) {
                    utilisateurDao.ajouter(new Utilisateur(login.trim(), MotDePasseUtil.hacher(motDePasse),
                            Role.CLIENT, client.getId()));
                }
            });
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void modifier(Client client) throws RegleMetierException {
        valider(client);
        try {
            verifierUnicite(client);
            clientDao.modifier(client);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Un client encore titulaire d'un compte ne peut pas être supprimé (son accès est supprimé en cascade). */
    public void supprimer(int idClient) throws RegleMetierException {
        try {
            int nbComptes = titulaireDao.compterComptesDuClient(idClient);
            if (nbComptes > 0) {
                throw new RegleMetierException("Suppression impossible : ce client est titulaire de "
                        + nbComptes + " compte(s). Retirez-le des comptes ou fermez-les d'abord.");
            }
            clientDao.supprimer(idClient);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Fiche du client connecté. */
    public Client maFiche(Utilisateur acteur) throws RegleMetierException {
        if (acteur == null || acteur.getIdClient() == null) {
            throw new RegleMetierException("Accès réservé aux clients.");
        }
        return trouverParId(acteur.getIdClient());
    }

    /**
     * Le client connecté modifie SES coordonnées (email, téléphone, adresse).
     * L'identifiant du client vient de la session, jamais d'une saisie : impossible de modifier un autre client.
     */
    public void modifierMesCoordonnees(Utilisateur acteur, String email, String telephone, String adresse)
            throws RegleMetierException {
        Client client = maFiche(acteur);
        client.setEmail(email == null ? null : email.trim());
        client.setTelephone(telephone == null ? null : telephone.trim());
        client.setAdresse(adresse == null ? null : adresse.trim());
        modifier(client);
    }

    // ----------------------------------------------------------------------

    /** Contrôle de tous les champs ; lève une exception avec le premier problème trouvé. */
    private void valider(Client c) throws RegleMetierException {
        if (ValidationUtil.estVide(c.getNom()) || ValidationUtil.estVide(c.getPrenom())) {
            throw new RegleMetierException("Le nom et le prénom sont obligatoires.");
        }
        if (!ValidationUtil.cinValide(c.getCin())) {
            throw new RegleMetierException("La CIN doit comporter exactement 8 chiffres.");
        }
        if (!ValidationUtil.emailValide(c.getEmail())) {
            throw new RegleMetierException("L'adresse email n'est pas valide (exemple : nom@domaine.tn).");
        }
        if (!ValidationUtil.telephoneValide(c.getTelephone())) {
            throw new RegleMetierException("Le téléphone doit comporter exactement 8 chiffres.");
        }
        if (c.getDateNaissance() == null) {
            throw new RegleMetierException("La date de naissance est obligatoire (format jj/mm/aaaa).");
        }
        if (c.getDateNaissance().isAfter(LocalDate.now().minusYears(AGE_MINIMUM))) {
            throw new RegleMetierException("Le client doit être majeur (au moins " + AGE_MINIMUM + " ans).");
        }
        c.setNom(c.getNom().trim());
        c.setPrenom(c.getPrenom().trim());
        c.setCin(c.getCin().trim());
        c.setEmail(c.getEmail().trim().toLowerCase());
        c.setTelephone(c.getTelephone().trim());
        c.setAdresse(ValidationUtil.estVide(c.getAdresse()) ? null : c.getAdresse().trim());
    }

    /** La CIN et l'email doivent être uniques (en excluant le client lui-même lors d'une modification). */
    private void verifierUnicite(Client c) throws SQLException, RegleMetierException {
        Client memeCin = clientDao.trouverParCin(c.getCin());
        if (memeCin != null && memeCin.getId() != c.getId()) {
            throw new RegleMetierException("Un client avec la CIN " + c.getCin() + " existe déjà.");
        }
        Client memeEmail = clientDao.trouverParEmail(c.getEmail());
        if (memeEmail != null && memeEmail.getId() != c.getId()) {
            throw new RegleMetierException("L'adresse email " + c.getEmail() + " est déjà utilisée.");
        }
    }
}
