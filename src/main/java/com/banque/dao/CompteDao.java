package com.banque.dao;

import com.banque.modele.Compte;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Accès aux données de la table compte. */
public interface CompteDao extends Dao<Compte> {

    Compte trouverParNumero(String numero) throws SQLException;

    /** Comptes dont le client est titulaire (seul ou en compte joint). */
    List<Compte> trouverParClient(int idClient) throws SQLException;

    /** Filtre combiné ; un critère null est ignoré. Résultat trié par numéro. */
    List<Compte> filtrer(TypeCompte type, StatutCompte statut, Integer idAgence) throws SQLException;

    /**
     * Ajoute {@code variation} au solde (négative pour un débit) directement en SQL :
     * {@code solde = solde + ?}. Seul moyen de changer un solde : modifier() ne touche pas au solde.
     */
    boolean modifierSolde(int idCompte, BigDecimal variation) throws SQLException;

    boolean modifierStatut(int idCompte, StatutCompte statut) throws SQLException;

    int compterParAgence(int idAgence) throws SQLException;

    /** Identifiant que MySQL attribuera probablement au prochain compte (sert à fabriquer le numéro). */
    int prochainIdentifiant() throws SQLException;

    Map<StatutCompte, Integer> compterParStatut() throws SQLException;

    Map<TypeCompte, BigDecimal> sommeSoldesParType() throws SQLException;
}
