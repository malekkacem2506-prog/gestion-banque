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

/** Règle 2 : total des retraits + virements émis ≤ 2 000 TND par compte et par jour. */
@DisplayName("Règle 2 — Plafond journalier")
class PlafondJournalierTest extends TestServiceBase {

    private final OperationService service = new OperationService();

    @Test
    @DisplayName("On peut débiter jusqu'à exactement 2 000 TND dans la journée")
    void debitJusquAuPlafondAccepte() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "10000", "0");

        service.effectuerRetrait(compte.getId(), new BigDecimal("1500"), null);
        assertDoesNotThrow(() -> service.effectuerRetrait(compte.getId(), new BigDecimal("500"), null));

        assertEquals(new BigDecimal("8000.000"), donnees.solde(compte.getId()));
    }

    @Test
    @DisplayName("Le débit qui ferait dépasser 2 000 TND est refusé")
    void depassementRefuse() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "10000", "0");
        service.effectuerRetrait(compte.getId(), new BigDecimal("1500"), null);

        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> service.effectuerRetrait(compte.getId(), new BigDecimal("500.001"), null));

        assertTrue(e.getMessage().contains("Plafond journalier"));
        assertEquals(new BigDecimal("8500.000"), donnees.solde(compte.getId()));
    }

    @Test
    @DisplayName("Les virements émis comptent dans le plafond")
    void virementsComptentDansLePlafond() throws Exception {
        Client client = donnees.creerClient();
        Compte source = donnees.creerCourant(client, "10000", "0");
        Compte destination = donnees.creerCourant(client, "0", "0");
        service.effectuerVirement(null, source.getId(), destination.getNumero(), new BigDecimal("1800"), null);

        // Même scénario que le compte de démo SOU-000003 : 1 800 déjà sortis, 300 de plus est refusé
        assertThrows(RegleMetierException.class,
                () -> service.effectuerVirement(null, source.getId(), destination.getNumero(), new BigDecimal("300"), null));
        assertThrows(RegleMetierException.class,
                () -> service.effectuerRetrait(source.getId(), new BigDecimal("300"), null));
    }

    @Test
    @DisplayName("Les dépôts ne comptent pas dans le plafond")
    void depotsNeComptentPas() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "0", "0");
        service.effectuerDepot(compte.getId(), new BigDecimal("5000"), null);

        assertDoesNotThrow(() -> service.effectuerRetrait(compte.getId(), new BigDecimal("2000"), null));
    }

    @Test
    @DisplayName("Le plafond s'applique compte par compte")
    void plafondParCompte() throws Exception {
        Client client = donnees.creerClient();
        Compte compte1 = donnees.creerCourant(client, "5000", "0");
        Compte compte2 = donnees.creerCourant(client, "5000", "0");
        service.effectuerRetrait(compte1.getId(), new BigDecimal("2000"), null);

        assertDoesNotThrow(() -> service.effectuerRetrait(compte2.getId(), new BigDecimal("2000"), null));
    }

    @Test
    @DisplayName("Le compte crédité par un virement n'est pas pénalisé")
    void creditNeCompteePas() throws Exception {
        Client client = donnees.creerClient();
        Compte source = donnees.creerCourant(client, "5000", "0");
        Compte destination = donnees.creerCourant(client, "5000", "0");
        service.effectuerVirement(null, source.getId(), destination.getNumero(), new BigDecimal("2000"), null);

        assertDoesNotThrow(() -> service.effectuerRetrait(destination.getId(), new BigDecimal("2000"), null));
    }
}
