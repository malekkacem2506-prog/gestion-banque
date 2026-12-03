package com.banque.service;

import com.banque.modele.Client;
import com.banque.modele.Compte;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règle 1 : solde et découvert autorisé. */
@DisplayName("Règle 1 — Solde et découvert autorisé")
class RegleDecouvertTest extends TestServiceBase {

    private final OperationService service = new OperationService();

    @Test
    @DisplayName("Un retrait qui reste dans le découvert est accepté")
    void retraitDansLeDecouvertAccepte() throws Exception {
        Client client = donnees.creerClient();
        Compte compte = donnees.creerCourant(client, "100", "500");

        service.effectuerRetrait(compte.getId(), new BigDecimal("550"), null);

        assertEquals(new BigDecimal("-450.000"), donnees.solde(compte.getId()));
    }

    @Test
    @DisplayName("Un retrait qui atteint exactement la limite du découvert est accepté")
    void retraitJusquALaLimiteExacte() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "100", "500");

        assertDoesNotThrow(() -> service.effectuerRetrait(compte.getId(), new BigDecimal("600"), null));
        assertEquals(new BigDecimal("-500.000"), donnees.solde(compte.getId()));
    }

    @Test
    @DisplayName("Un retrait qui dépasse le découvert est refusé et le solde ne change pas")
    void retraitAuDelaDuDecouvertRefuse() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "100", "500");

        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> service.effectuerRetrait(compte.getId(), new BigDecimal("600.001"), null));

        assertTrue(e.getMessage().contains("Solde insuffisant"));
        assertEquals(new BigDecimal("100.000"), donnees.solde(compte.getId()));
    }

    @Test
    @DisplayName("Un compte épargne ne peut jamais passer sous 0")
    void epargneNePeutPasEtreDebiteur() throws Exception {
        Compte epargne = donnees.creerEpargne(donnees.creerClient(), "300", "0.03");

        assertThrows(RegleMetierException.class,
                () -> service.effectuerRetrait(epargne.getId(), new BigDecimal("300.001"), null));
        service.effectuerRetrait(epargne.getId(), new BigDecimal("300"), null);

        assertEquals(new BigDecimal("0.000"), donnees.solde(epargne.getId()));
    }

    @Test
    @DisplayName("Un virement qui dépasserait le découvert est refusé")
    void virementAuDelaDuDecouvertRefuse() throws Exception {
        Client client = donnees.creerClient();
        Compte source = donnees.creerCourant(client, "-320", "400");     // comme le compte de démo SOU-000002
        Compte destination = donnees.creerCourant(client, "0", "0");

        assertThrows(RegleMetierException.class, () -> service.effectuerVirement(null, source.getId(),
                destination.getNumero(), new BigDecimal("100"), null));

        assertEquals(new BigDecimal("-320.000"), donnees.solde(source.getId()));
        assertEquals(new BigDecimal("0.000"), donnees.solde(destination.getId()));
    }

    @Test
    @DisplayName("Les montants nuls, négatifs ou à plus de 3 décimales sont refusés")
    void montantInvalideRefuse() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "1000", "0");

        assertThrows(RegleMetierException.class, () -> service.effectuerDepot(compte.getId(), BigDecimal.ZERO, null));
        assertThrows(RegleMetierException.class, () -> service.effectuerDepot(compte.getId(), new BigDecimal("-5"), null));
        assertThrows(RegleMetierException.class, () -> service.effectuerDepot(compte.getId(), new BigDecimal("1.0001"), null));
    }
}
