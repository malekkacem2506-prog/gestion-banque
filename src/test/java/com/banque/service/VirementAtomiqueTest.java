package com.banque.service;

import com.banque.dao.OperationDaoJdbc;
import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.Operation;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import com.banque.util.ConnexionBD;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règle 3 : un virement débite et crédite dans UNE transaction (tout ou rien). */
@DisplayName("Règle 3 — Virement atomique")
class VirementAtomiqueTest extends TestServiceBase {

    private final OperationService service = new OperationService();

    @Test
    @DisplayName("Un virement réussi débite la source, crédite la destination et enregistre l'opération")
    void virementReussi() throws Exception {
        Client client = donnees.creerClient();
        Compte source = donnees.creerCourant(client, "1000", "0");
        Compte destination = donnees.creerCourant(donnees.creerClient(), "200", "0");

        Operation op = service.effectuerVirement(null, source.getId(), destination.getNumero(),
                new BigDecimal("300.250"), "Loyer");

        assertEquals(new BigDecimal("699.750"), donnees.solde(source.getId()));
        assertEquals(new BigDecimal("500.250"), donnees.solde(destination.getId()));
        Operation enBase = new OperationDaoJdbc().trouverParId(op.getId());
        assertEquals(TypeOperation.VIREMENT, enBase.getType());
        assertEquals(destination.getId(), enBase.getIdCompteDestination());
        assertTrue(ConnexionBD.getInstance().getConnexion().getAutoCommit(), "L'autocommit doit être rétabli");
    }

    @Test
    @DisplayName("Si une étape échoue au milieu du virement, rollback : aucun solde ne change")
    void echecEnCoursDeTransactionAnnuleTout() throws Exception {
        Client client = donnees.creerClient();
        Compte source = donnees.creerCourant(client, "1000", "0");
        Compte destination = donnees.creerCourant(client, "200", "0");
        int operationsAvant = new OperationDaoJdbc().compterParCompte(source.getId());

        // Un libellé de 200 caractères dépasse VARCHAR(150) : le débit et le crédit sont déjà
        // exécutés quand l'INSERT de l'opération (3e étape) échoue. Le rollback doit tout annuler.
        String libelleTropLong = "x".repeat(200);
        assertThrows(ErreurTechniqueException.class, () -> service.effectuerVirement(null, source.getId(),
                destination.getNumero(), new BigDecimal("300"), libelleTropLong));

        assertEquals(new BigDecimal("1000.000"), donnees.solde(source.getId()), "Source non débitée");
        assertEquals(new BigDecimal("200.000"), donnees.solde(destination.getId()), "Destination non créditée");
        assertEquals(operationsAvant, new OperationDaoJdbc().compterParCompte(source.getId()), "Aucune opération");
        assertTrue(ConnexionBD.getInstance().getConnexion().getAutoCommit(), "L'autocommit doit être rétabli");
    }

    @Test
    @DisplayName("Virement vers un compte inexistant refusé")
    void destinationInexistante() throws Exception {
        Compte source = donnees.creerCourant(donnees.creerClient(), "1000", "0");

        assertThrows(RegleMetierException.class, () -> service.effectuerVirement(null, source.getId(),
                "XXX-999999", new BigDecimal("10"), null));
        assertEquals(new BigDecimal("1000.000"), donnees.solde(source.getId()));
    }

    @Test
    @DisplayName("Virement vers le même compte refusé")
    void memeCompteRefuse() throws Exception {
        Compte source = donnees.creerCourant(donnees.creerClient(), "1000", "0");

        assertThrows(RegleMetierException.class, () -> service.effectuerVirement(null, source.getId(),
                source.getNumero(), new BigDecimal("10"), null));
    }

    @Test
    @DisplayName("Un client ne peut pas virer depuis le compte d'un autre client")
    void clientNePeutPasVirerDepuisUnCompteQuiNEstPasLeSien() throws Exception {
        Client proprietaire = donnees.creerClient();
        Client intrus = donnees.creerClient();
        Compte compteDuProprietaire = donnees.creerCourant(proprietaire, "1000", "0");
        Compte compteIntrus = donnees.creerCourant(intrus, "0", "0");
        Utilisateur sessionIntrus = donnees.creerUtilisateur(intrus, "secret123");

        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> service.effectuerVirement(sessionIntrus, compteDuProprietaire.getId(),
                        compteIntrus.getNumero(), new BigDecimal("500"), null));

        assertTrue(e.getMessage().contains("vos comptes"));
        assertEquals(new BigDecimal("1000.000"), donnees.solde(compteDuProprietaire.getId()));
    }

    @Test
    @DisplayName("Un client peut virer depuis un compte joint dont il est co-titulaire")
    void coTitulairePeutVirer() throws Exception {
        Client titulaire1 = donnees.creerClient();
        Client titulaire2 = donnees.creerClient();
        Compte joint = donnees.creerCourant(titulaire1, "1000", "0");
        new CompteService().ajouterTitulaire(joint.getId(), titulaire2.getId());
        Compte destination = donnees.creerCourant(titulaire2, "0", "0");
        Utilisateur session = donnees.creerUtilisateur(titulaire2, "secret123");

        service.effectuerVirement(session, joint.getId(), destination.getNumero(), new BigDecimal("100"), null);

        assertEquals(new BigDecimal("900.000"), donnees.solde(joint.getId()));
    }
}
