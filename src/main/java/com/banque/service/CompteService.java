package com.banque.service;

import com.banque.dao.AgenceDao;
import com.banque.dao.AgenceDaoJdbc;
import com.banque.dao.ClientDao;
import com.banque.dao.ClientDaoJdbc;
import com.banque.dao.CompteDao;
import com.banque.dao.CompteDaoJdbc;
import com.banque.dao.OperationDao;
import com.banque.dao.OperationDaoJdbc;
import com.banque.dao.TitulaireCompteDao;
import com.banque.dao.TitulaireCompteDaoJdbc;
import com.banque.modele.Agence;
import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.StatutCompte;
import com.banque.modele.TitulaireCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.Utilisateur;
import com.banque.util.FormatUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Gestion des comptes : ouverture, modification, titulaires, blocage, fermeture (règle 4). */
public class CompteService {

    private final CompteDao compteDao = new CompteDaoJdbc();
    private final AgenceDao agenceDao = new AgenceDaoJdbc();
    private final ClientDao clientDao = new ClientDaoJdbc();
    private final TitulaireCompteDao titulaireDao = new TitulaireCompteDaoJdbc();
    private final OperationDao operationDao = new OperationDaoJdbc();

    public List<Compte> lister() {
        try {
            return compteDao.trouverTous();
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Filtre par type, statut et agence (null = pas de filtre sur ce critère). */
    public List<Compte> filtrer(TypeCompte type, StatutCompte statut, Integer idAgence) {
        try {
            return compteDao.filtrer(type, statut, idAgence);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public Compte trouverParId(int idCompte) {
        try {
            return compteDao.trouverParId(idCompte);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Retourne le compte ayant ce numéro, ou null. */
    public Compte trouverParNumero(String numero) {
        try {
            return compteDao.trouverParNumero(numero == null ? "" : numero.trim().toUpperCase());
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Les comptes du client connecté, et seulement les siens. */
    public List<Compte> mesComptes(Utilisateur acteur) throws RegleMetierException {
        if (acteur == null || acteur.getIdClient() == null) {
            throw new RegleMetierException("Accès réservé aux clients.");
        }
        try {
            return compteDao.trouverParClient(acteur.getIdClient());
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public List<Client> titulaires(int idCompte) {
        try {
            return titulaireDao.trouverTitulaires(idCompte);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /**
     * Ouvre un compte pour un ou plusieurs titulaires (plusieurs = compte joint).
     * Le numéro est généré à partir du code agence : SOU-000016. Solde initial : 0.
     */
    public Compte ouvrirCompte(TypeCompte type, int idAgence, BigDecimal decouvert, BigDecimal taux,
                               List<Integer> idTitulaires) throws RegleMetierException {
        if (type == null) {
            throw new RegleMetierException("Veuillez choisir le type de compte.");
        }
        if (idTitulaires == null || idTitulaires.isEmpty()) {
            throw new RegleMetierException("Un compte doit avoir au moins un titulaire.");
        }
        Set<Integer> titulairesUniques = new LinkedHashSet<>(idTitulaires);
        try {
            Agence agence = agenceDao.trouverParId(idAgence);
            if (agence == null) {
                throw new RegleMetierException("Veuillez choisir une agence.");
            }
            for (int idClient : titulairesUniques) {
                if (clientDao.trouverParId(idClient) == null) {
                    throw new RegleMetierException("Titulaire introuvable.");
                }
            }
            Compte compte = new Compte();
            compte.setType(type);
            compte.setIdAgence(idAgence);
            compte.setSolde(BigDecimal.ZERO.setScale(3));
            compte.setStatut(StatutCompte.ACTIF);
            compte.setDateOuverture(LocalDate.now());
            appliquerConditions(compte, decouvert, taux);
            compte.setNumero(agence.getCode() + "-" + String.format("%06d", compteDao.prochainIdentifiant()));

            // Le compte et ses titulaires sont créés ensemble ou pas du tout
            Transaction.executer(() -> {
                compteDao.ajouter(compte);
                for (int idClient : titulairesUniques) {
                    titulaireDao.ajouter(new TitulaireCompte(idClient, compte.getId()));
                }
            });
            return compte;
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Modifie l'agence, le découvert (compte courant) ou le taux (compte épargne). Le type ne change pas. */
    public void modifierCompte(int idCompte, int idAgence, BigDecimal decouvert, BigDecimal taux)
            throws RegleMetierException {
        try {
            Compte compte = charger(idCompte);
            if (compte.getStatut() == StatutCompte.FERME) {
                throw new RegleMetierException("Un compte fermé ne peut plus être modifié.");
            }
            if (agenceDao.trouverParId(idAgence) == null) {
                throw new RegleMetierException("Veuillez choisir une agence.");
            }
            appliquerConditions(compte, decouvert, taux);
            // Le solde actuel doit rester compatible avec le nouveau découvert
            if (compte.getSolde().compareTo(compte.getDecouvertAutorise().negate()) < 0) {
                throw new RegleMetierException("Le nouveau découvert est insuffisant : le compte est actuellement à "
                        + FormatUtil.montant(compte.getSolde()) + ".");
            }
            compte.setIdAgence(idAgence);
            compteDao.modifier(compte);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void bloquer(int idCompte) throws RegleMetierException {
        try {
            Compte compte = charger(idCompte);
            if (compte.getStatut() != StatutCompte.ACTIF) {
                throw new RegleMetierException("Seul un compte actif peut être bloqué (statut actuel : "
                        + compte.getStatut() + ").");
            }
            compteDao.modifierStatut(idCompte, StatutCompte.BLOQUE);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void debloquer(int idCompte) throws RegleMetierException {
        try {
            Compte compte = charger(idCompte);
            if (compte.getStatut() != StatutCompte.BLOQUE) {
                throw new RegleMetierException("Ce compte n'est pas bloqué.");
            }
            compteDao.modifierStatut(idCompte, StatutCompte.ACTIF);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Règle 4 : un compte ne peut être fermé que si son solde vaut exactement 0. */
    public void fermer(int idCompte) throws RegleMetierException {
        try {
            Compte compte = charger(idCompte);
            if (compte.getStatut() == StatutCompte.FERME) {
                throw new RegleMetierException("Ce compte est déjà fermé.");
            }
            if (compte.getSolde().compareTo(BigDecimal.ZERO) != 0) {
                throw new RegleMetierException("Impossible de fermer le compte " + compte.getNumero()
                        + " : son solde doit être exactement 0,000 TND (solde actuel : "
                        + FormatUtil.montant(compte.getSolde()) + ").");
            }
            compteDao.modifierStatut(idCompte, StatutCompte.FERME);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Suppression définitive, seulement pour un compte sans aucune opération (ouvert par erreur). */
    public void supprimer(int idCompte) throws RegleMetierException {
        try {
            charger(idCompte);
            if (operationDao.compterParCompte(idCompte) > 0) {
                throw new RegleMetierException("Ce compte possède un historique d'opérations : il ne peut pas "
                        + "être supprimé. Fermez-le à la place.");
            }
            compteDao.supprimer(idCompte);   // ses lignes titulaire_compte sont supprimées en cascade
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void ajouterTitulaire(int idCompte, int idClient) throws RegleMetierException {
        try {
            Compte compte = charger(idCompte);
            if (compte.getStatut() == StatutCompte.FERME) {
                throw new RegleMetierException("Impossible d'ajouter un titulaire à un compte fermé.");
            }
            if (clientDao.trouverParId(idClient) == null) {
                throw new RegleMetierException("Client introuvable.");
            }
            if (titulaireDao.estTitulaire(idClient, idCompte)) {
                throw new RegleMetierException("Ce client est déjà titulaire de ce compte.");
            }
            titulaireDao.ajouter(new TitulaireCompte(idClient, idCompte));
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public void retirerTitulaire(int idCompte, int idClient) throws RegleMetierException {
        try {
            if (titulaireDao.compterTitulaires(idCompte) <= 1) {
                throw new RegleMetierException("Un compte doit garder au moins un titulaire.");
            }
            titulaireDao.supprimer(idClient, idCompte);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    // ----------------------------------------------------------------------

    /**
     * Applique découvert et taux selon le type :
     * compte courant → découvert ≥ 0 et pas d'intérêts ; compte épargne → pas de découvert, taux entre 0 et 100 %.
     */
    private void appliquerConditions(Compte compte, BigDecimal decouvert, BigDecimal taux) throws RegleMetierException {
        if (compte.getType() == TypeCompte.COURANT) {
            if (decouvert == null || decouvert.signum() < 0 || decouvert.stripTrailingZeros().scale() > 3) {
                throw new RegleMetierException("Le découvert autorisé doit être un montant positif ou nul.");
            }
            compte.setDecouvertAutorise(decouvert);
            compte.setTauxInteret(BigDecimal.ZERO);
        } else {
            if (taux == null || taux.signum() < 0 || taux.compareTo(BigDecimal.ONE) > 0
                    || taux.stripTrailingZeros().scale() > 4) {
                throw new RegleMetierException("Le taux d'intérêt doit être compris entre 0 et 100 % "
                        + "(au plus 2 décimales, ex. 3,5).");
            }
            compte.setDecouvertAutorise(BigDecimal.ZERO);
            compte.setTauxInteret(taux);
        }
    }

    private Compte charger(int idCompte) throws SQLException, RegleMetierException {
        Compte compte = compteDao.trouverParId(idCompte);
        if (compte == null) {
            throw new RegleMetierException("Compte introuvable.");
        }
        return compte;
    }
}
