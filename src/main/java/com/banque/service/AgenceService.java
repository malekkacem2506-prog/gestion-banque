package com.banque.service;

import com.banque.dao.AgenceDao;
import com.banque.dao.AgenceDaoJdbc;
import com.banque.dao.CompteDao;
import com.banque.dao.CompteDaoJdbc;
import com.banque.modele.Agence;
import com.banque.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

/** Gestion des agences (administrateur). */
public class AgenceService {

    private final AgenceDao agenceDao = new AgenceDaoJdbc();
    private final CompteDao compteDao = new CompteDaoJdbc();

    public List<Agence> lister() {
        try {
            return agenceDao.trouverTous();
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void ajouter(Agence agence) throws RegleMetierException {
        valider(agence);
        try {
            if (agenceDao.trouverParCode(agence.getCode()) != null) {
                throw new RegleMetierException("Une agence avec le code « " + agence.getCode() + " » existe déjà.");
            }
            agenceDao.ajouter(agence);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void modifier(Agence agence) throws RegleMetierException {
        valider(agence);
        try {
            Agence autre = agenceDao.trouverParCode(agence.getCode());
            if (autre != null && autre.getId() != agence.getId()) {
                throw new RegleMetierException("Une autre agence utilise déjà le code « " + agence.getCode() + " ».");
            }
            agenceDao.modifier(agence);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Une agence qui gère encore des comptes ne peut pas être supprimée. */
    public void supprimer(int idAgence) throws RegleMetierException {
        try {
            int nbComptes = compteDao.compterParAgence(idAgence);
            if (nbComptes > 0) {
                throw new RegleMetierException("Suppression impossible : cette agence gère encore "
                        + nbComptes + " compte(s).");
            }
            agenceDao.supprimer(idAgence);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    private void valider(Agence agence) throws RegleMetierException {
        if (ValidationUtil.estVide(agence.getCode()) || ValidationUtil.estVide(agence.getNom())
                || ValidationUtil.estVide(agence.getVille())) {
            throw new RegleMetierException("Le code, le nom et la ville de l'agence sont obligatoires.");
        }
        agence.setCode(agence.getCode().trim().toUpperCase());
        if (!agence.getCode().matches("[A-Z0-9]{2,10}")) {
            throw new RegleMetierException("Le code agence doit contenir 2 à 10 lettres ou chiffres.");
        }
        agence.setNom(agence.getNom().trim());
        agence.setVille(agence.getVille().trim());
    }
}
