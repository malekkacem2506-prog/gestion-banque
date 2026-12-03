package com.banque.service;

import com.banque.dao.CompteDao;
import com.banque.dao.CompteDaoJdbc;
import com.banque.dao.OperationDao;
import com.banque.dao.OperationDaoJdbc;
import com.banque.dao.TitulaireCompteDao;
import com.banque.dao.TitulaireCompteDaoJdbc;
import com.banque.modele.Compte;
import com.banque.modele.CritereOperation;
import com.banque.modele.Operation;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import com.banque.util.ConnexionBD;
import com.banque.util.FormatUtil;
import com.banque.util.ValidationUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Opérations bancaires : dépôt, retrait, virement, versement des intérêts, historique.
 * <b>C'est ici que sont appliquées les règles de gestion</b> :
 * <ol>
 *   <li>Solde et découvert autorisé — {@link #verifierSoldeSuffisant}</li>
 *   <li>Plafond journalier de 2 000 TND — {@link #verifierPlafondJournalier}</li>
 *   <li>Virement atomique (transaction JDBC) — {@link #effectuerVirement}</li>
 *   <li>Aucune opération sur un compte bloqué ou fermé — {@link #verifierCompteActif}</li>
 *   <li>Intérêts mensuels des comptes épargne — {@link #verserInteretsDuMois}</li>
 * </ol>
 */
public class OperationService {

    /** Total maximum des retraits + virements émis par compte et par jour. */
    public static final BigDecimal PLAFOND_JOURNALIER = new BigDecimal("2000.000");

    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH);

    private final CompteDao compteDao = new CompteDaoJdbc();
    private final OperationDao operationDao = new OperationDaoJdbc();
    private final TitulaireCompteDao titulaireDao = new TitulaireCompteDaoJdbc();

    // =====================================================================
    //  Dépôt et retrait (administrateur, au guichet)
    // =====================================================================

    public Operation effectuerDepot(int idCompte, BigDecimal montant, String libelle) throws RegleMetierException {
        BigDecimal somme = verifierMontant(montant);
        try {
            Compte compte = chargerCompte(idCompte);
            verifierCompteActif(compte);                                   // règle 4

            Operation op = new Operation(TypeOperation.DEPOT, somme, LocalDateTime.now(),
                    compte.getId(), null, libelleOuDefaut(libelle, "Dépôt"));
            // Mise à jour du solde + enregistrement de l'opération : tout ou rien
            Transaction.executer(() -> {
                compteDao.modifierSolde(compte.getId(), somme);
                operationDao.ajouter(op);
            });
            return op;
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    public Operation effectuerRetrait(int idCompte, BigDecimal montant, String libelle) throws RegleMetierException {
        BigDecimal somme = verifierMontant(montant);
        try {
            Compte compte = chargerCompte(idCompte);
            verifierCompteActif(compte);                                   // règle 4
            verifierSoldeSuffisant(compte, somme);                         // règle 1
            verifierPlafondJournalier(compte, somme);                      // règle 2

            Operation op = new Operation(TypeOperation.RETRAIT, somme, LocalDateTime.now(),
                    compte.getId(), null, libelleOuDefaut(libelle, "Retrait"));
            Transaction.executer(() -> {
                compteDao.modifierSolde(compte.getId(), somme.negate());
                operationDao.ajouter(op);
            });
            return op;
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    // =====================================================================
    //  Virement (règle 3 : transaction atomique)
    // =====================================================================

    /**
     * Vire {@code montant} du compte source vers le compte dont le numéro est donné.
     *
     * <p>Étape 1 : toutes les règles sont vérifiées AVANT de modifier quoi que ce soit.<br>
     * Étape 2 : débit, crédit et enregistrement de l'opération dans UNE transaction JDBC.
     * Si l'une des trois requêtes échoue, rollback() annule les autres : l'argent ne peut
     * jamais « disparaître » (débité mais pas crédité) ni être « créé » (crédité mais pas débité).</p>
     *
     * @param acteur l'utilisateur connecté ; un CLIENT ne peut virer que depuis ses propres comptes
     */
    public Operation effectuerVirement(Utilisateur acteur, int idCompteSource, String numeroDestination,
                                       BigDecimal montant, String libelle) throws RegleMetierException {
        BigDecimal somme = verifierMontant(montant);
        if (ValidationUtil.estVide(numeroDestination)) {
            throw new RegleMetierException("Veuillez saisir le numéro du compte destinataire.");
        }

        Connection connexion = null;
        try {
            // ---------- Étape 1 : vérifications ----------
            Compte source = chargerCompte(idCompteSource);
            Compte destination = compteDao.trouverParNumero(numeroDestination.trim().toUpperCase());
            if (destination == null) {
                throw new RegleMetierException("Le compte destinataire « " + numeroDestination.trim() + " » n'existe pas.");
            }
            if (destination.getId() == source.getId()) {
                throw new RegleMetierException("Le compte destinataire doit être différent du compte source.");
            }
            if (acteur != null && !acteur.estAdmin()
                    && !titulaireDao.estTitulaire(acteur.getIdClient(), source.getId())) {
                throw new RegleMetierException("Vous ne pouvez effectuer un virement que depuis l'un de vos comptes.");
            }
            verifierCompteActif(source);                                   // règle 4
            verifierCompteActif(destination);                              // règle 4
            verifierSoldeSuffisant(source, somme);                         // règle 1
            verifierPlafondJournalier(source, somme);                      // règle 2

            Operation op = new Operation(TypeOperation.VIREMENT, somme, LocalDateTime.now(),
                    source.getId(), destination.getId(),
                    libelleOuDefaut(libelle, "Virement vers " + destination.getNumero()));

            // ---------- Étape 2 : transaction (règle 3) ----------
            connexion = ConnexionBD.getInstance().getConnexion();
            connexion.setAutoCommit(false);                  // début de la transaction

            compteDao.modifierSolde(source.getId(), somme.negate());       // 1) débit
            compteDao.modifierSolde(destination.getId(), somme);           // 2) crédit
            operationDao.ajouter(op);                                       // 3) historique

            connexion.commit();                              // tout est validé ensemble
            return op;
        } catch (SQLException e) {
            Transaction.annuler(connexion);                  // rollback : rien n'a changé
            throw new ErreurTechniqueException(
                    "Le virement a échoué et a été entièrement annulé (aucun compte n'a été modifié). "
                            + "Détail : " + e.getMessage(), e);
        } finally {
            Transaction.retablirAutoCommit(connexion);
        }
    }

    // =====================================================================
    //  Intérêts des comptes épargne (règle 5)
    // =====================================================================

    /**
     * Verse les intérêts du mois en cours sur tous les comptes épargne actifs :
     * intérêt = solde × taux annuel / 12, arrondi au millime.
     * Un compte déjà crédité ce mois-ci est ignoré (on ne paie pas deux fois).
     *
     * @return les opérations INTERET créées (liste vide si rien à verser)
     */
    public List<Operation> verserInteretsDuMois() {
        try {
            return verserInterets(compteDao.filtrer(TypeCompte.EPARGNE, StatutCompte.ACTIF, null), YearMonth.now());
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /** Versement sur une liste de comptes donnée (visibilité package : utilisée par les tests). */
    List<Operation> verserInterets(List<Compte> comptes, YearMonth mois) {
        List<Operation> versements = new ArrayList<>();
        String libelle = "Intérêts " + mois.format(FORMAT_MOIS);
        // Une seule transaction : soit tous les comptes sont crédités, soit aucun.
        Transaction.executer(() -> {
            for (Compte compte : comptes) {
                if (compte.getType() != TypeCompte.EPARGNE || compte.getStatut() != StatutCompte.ACTIF
                        || operationDao.interetsDejaVerses(compte.getId(), mois)) {
                    continue;
                }
                BigDecimal interet = calculerInteretMensuel(compte);
                if (interet.signum() > 0) {
                    Operation op = new Operation(TypeOperation.INTERET, interet, LocalDateTime.now(),
                            compte.getId(), null, libelle);
                    compteDao.modifierSolde(compte.getId(), interet);
                    operationDao.ajouter(op);
                    versements.add(op);
                }
            }
        });
        return versements;
    }

    /** solde × taux / 12, arrondi au millime le plus proche ; 0 si le solde n'est pas positif. */
    public static BigDecimal calculerInteretMensuel(Compte compte) {
        if (compte.getSolde().signum() <= 0) {
            return BigDecimal.ZERO.setScale(3);
        }
        return compte.getSolde().multiply(compte.getTauxInteret())
                .divide(BigDecimal.valueOf(12), 3, RoundingMode.HALF_UP);
    }

    // =====================================================================
    //  Consultation de l'historique
    // =====================================================================

    /** Recherche multicritère sur toutes les opérations (administrateur). */
    public List<Operation> rechercher(CritereOperation critere) {
        try {
            return operationDao.filtrer(critere);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    /**
     * Recherche limitée aux comptes du client connecté : le filtre idClient est imposé ici,
     * dans le service, pour qu'un client ne puisse jamais voir les opérations des autres.
     */
    public List<Operation> rechercherPourClient(Utilisateur client, CritereOperation critere)
            throws RegleMetierException {
        if (client == null || client.getIdClient() == null) {
            throw new RegleMetierException("Accès réservé aux clients.");
        }
        try {
            if (critere.getIdCompte() != null && !titulaireDao.estTitulaire(client.getIdClient(), critere.getIdCompte())) {
                throw new RegleMetierException("Vous n'avez pas accès à ce compte.");
            }
            critere.setIdClient(client.getIdClient());
            return operationDao.filtrer(critere);
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }

    // =====================================================================
    //  Règles de gestion (méthodes de vérification)
    // =====================================================================

    /** Règle 4 : aucune opération sur un compte BLOQUE ou FERME. */
    void verifierCompteActif(Compte compte) throws RegleMetierException {
        if (compte.getStatut() == StatutCompte.BLOQUE) {
            throw new RegleMetierException("Opération refusée : le compte " + compte.getNumero() + " est bloqué.");
        }
        if (compte.getStatut() == StatutCompte.FERME) {
            throw new RegleMetierException("Opération refusée : le compte " + compte.getNumero() + " est fermé.");
        }
    }

    /**
     * Règle 1 : après le débit, le solde doit rester ≥ −découvert autorisé (compte courant)
     * ou ≥ 0 (compte épargne, qui ne peut jamais être débiteur).
     */
    void verifierSoldeSuffisant(Compte compte, BigDecimal montant) throws RegleMetierException {
        BigDecimal soldeMinimum = compte.getType() == TypeCompte.EPARGNE
                ? BigDecimal.ZERO
                : compte.getDecouvertAutorise().negate();
        BigDecimal soldeApres = compte.getSolde().subtract(montant);

        if (soldeApres.compareTo(soldeMinimum) < 0) {
            BigDecimal maximum = compte.getSolde().subtract(soldeMinimum).max(BigDecimal.ZERO);
            if (compte.getType() == TypeCompte.EPARGNE) {
                throw new RegleMetierException("Solde insuffisant : un compte épargne ne peut pas être débiteur. "
                        + "Montant maximum disponible : " + FormatUtil.montant(maximum) + ".");
            }
            throw new RegleMetierException("Solde insuffisant : le découvert autorisé de "
                    + FormatUtil.montant(compte.getDecouvertAutorise()) + " serait dépassé "
                    + "(solde actuel " + FormatUtil.montant(compte.getSolde())
                    + "). Montant maximum disponible : " + FormatUtil.montant(maximum) + ".");
        }
    }

    /** Règle 2 : retraits + virements émis aujourd'hui + ce montant ≤ plafond journalier. */
    void verifierPlafondJournalier(Compte compte, BigDecimal montant) throws SQLException, RegleMetierException {
        BigDecimal dejaDebite = operationDao.totalDebitsDuJour(compte.getId(), LocalDate.now());
        if (dejaDebite.add(montant).compareTo(PLAFOND_JOURNALIER) > 0) {
            BigDecimal reste = PLAFOND_JOURNALIER.subtract(dejaDebite).max(BigDecimal.ZERO);
            throw new RegleMetierException("Plafond journalier de " + FormatUtil.montant(PLAFOND_JOURNALIER)
                    + " dépassé pour le compte " + compte.getNumero() + " : "
                    + FormatUtil.montant(dejaDebite) + " déjà débités aujourd'hui, il reste "
                    + FormatUtil.montant(reste) + ".");
        }
    }

    /** Montant strictement positif, au plus 3 décimales ; retourné avec exactement 3 décimales. */
    private BigDecimal verifierMontant(BigDecimal montant) throws RegleMetierException {
        if (!ValidationUtil.montantValide(montant)) {
            throw new RegleMetierException("Le montant doit être un nombre positif avec au plus 3 décimales.");
        }
        return montant.setScale(3, RoundingMode.UNNECESSARY);
    }

    private Compte chargerCompte(int idCompte) throws SQLException, RegleMetierException {
        Compte compte = compteDao.trouverParId(idCompte);
        if (compte == null) {
            throw new RegleMetierException("Compte introuvable.");
        }
        return compte;
    }

    private static String libelleOuDefaut(String libelle, String defaut) {
        return ValidationUtil.estVide(libelle) ? defaut : libelle.trim();
    }
}
