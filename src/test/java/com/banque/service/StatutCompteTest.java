package com.banque.service;

import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règle 4 : aucune opération sur un compte bloqué ou fermé ; fermeture seulement à solde nul. */
@DisplayName("Règle 4 — Statut du compte")
class StatutCompteTest extends TestServiceBase {

    private final OperationService operations = new OperationService();
    private final CompteService comptes = new CompteService();

    @Test
    @DisplayName("Dépôt, retrait et virement refusés sur un compte bloqué")
    void operationsRefuseesSurCompteBloque() throws Exception {
        Client client = donnees.creerClient();
        Compte bloque = donnees.creerCompte(client, TypeCompte.COURANT, "750", "200", "0", StatutCompte.BLOQUE);
        Compte autre = donnees.creerCourant(client, "0", "0");

        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> operations.effectuerDepot(bloque.getId(), new BigDecimal("10"), null));
        assertTrue(e.getMessage().contains("bloqué"));
        assertThrows(RegleMetierException.class,
                () -> operations.effectuerRetrait(bloque.getId(), new BigDecimal("10"), null));
        assertThrows(RegleMetierException.class,
                () -> operations.effectuerVirement(null, bloque.getId(), autre.getNumero(), new BigDecimal("10"), null));
        assertEquals(new BigDecimal("750.000"), donnees.solde(bloque.getId()));
    }

    @Test
    @DisplayName("Un virement VERS un compte bloqué ou fermé est aussi refusé")
    void virementVersCompteBloqueRefuse() throws Exception {
        Client client = donnees.creerClient();
        Compte source = donnees.creerCourant(client, "1000", "0");
        Compte bloque = donnees.creerCompte(client, TypeCompte.COURANT, "0", "0", "0", StatutCompte.BLOQUE);
        Compte ferme = donnees.creerCompte(client, TypeCompte.COURANT, "0", "0", "0", StatutCompte.FERME);

        assertThrows(RegleMetierException.class, () -> operations.effectuerVirement(null, source.getId(),
                bloque.getNumero(), new BigDecimal("10"), null));
        assertThrows(RegleMetierException.class, () -> operations.effectuerVirement(null, source.getId(),
                ferme.getNumero(), new BigDecimal("10"), null));
        assertEquals(new BigDecimal("1000.000"), donnees.solde(source.getId()));
    }

    @Test
    @DisplayName("Opérations refusées sur un compte fermé")
    void operationsRefuseesSurCompteFerme() throws Exception {
        Compte ferme = donnees.creerCompte(donnees.creerClient(), TypeCompte.COURANT, "0", "0", "0", StatutCompte.FERME);

        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> operations.effectuerDepot(ferme.getId(), new BigDecimal("10"), null));
        assertTrue(e.getMessage().contains("fermé"));
    }

    @Test
    @DisplayName("Fermeture refusée si le solde n'est pas exactement 0")
    void fermetureRefuseeSiSoldeNonNul() throws Exception {
        Client client = donnees.creerClient();
        Compte positif = donnees.creerCourant(client, "0.001", "0");
        Compte negatif = donnees.creerCourant(client, "-50", "100");

        assertThrows(RegleMetierException.class, () -> comptes.fermer(positif.getId()));
        assertThrows(RegleMetierException.class, () -> comptes.fermer(negatif.getId()));
        assertEquals(StatutCompte.ACTIF, comptes.trouverParId(positif.getId()).getStatut());
    }

    @Test
    @DisplayName("Fermeture acceptée si le solde vaut 0, puis plus aucune opération")
    void fermetureAcceptee() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "100", "0");
        operations.effectuerRetrait(compte.getId(), new BigDecimal("100"), null);

        comptes.fermer(compte.getId());

        assertEquals(StatutCompte.FERME, comptes.trouverParId(compte.getId()).getStatut());
        assertThrows(RegleMetierException.class, () -> comptes.debloquer(compte.getId()));
        assertThrows(RegleMetierException.class,
                () -> operations.effectuerDepot(compte.getId(), new BigDecimal("1"), null));
    }

    @Test
    @DisplayName("Bloquer puis débloquer un compte")
    void bloquerPuisDebloquer() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "100", "0");

        comptes.bloquer(compte.getId());
        assertEquals(StatutCompte.BLOQUE, comptes.trouverParId(compte.getId()).getStatut());
        assertThrows(RegleMetierException.class, () -> comptes.bloquer(compte.getId()));

        comptes.debloquer(compte.getId());
        assertEquals(StatutCompte.ACTIF, comptes.trouverParId(compte.getId()).getStatut());
        operations.effectuerDepot(compte.getId(), new BigDecimal("1"), null);
        assertEquals(new BigDecimal("101.000"), donnees.solde(compte.getId()));
    }
}
