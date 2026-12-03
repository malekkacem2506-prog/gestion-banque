package com.banque.service;

import com.banque.dao.CompteDaoJdbc;
import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.Operation;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.TypeOperation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règle 5 : intérêts mensuels = solde × taux / 12, crédités et enregistrés comme opération. */
@DisplayName("Règle 5 — Intérêts des comptes épargne")
class InteretsEpargneTest extends TestServiceBase {

    private final OperationService service = new OperationService();

    @Test
    @DisplayName("Calcul : 6 000 × 3,5 % / 12 = 17,500")
    void calculSimple() {
        Compte c = new Compte();
        c.setSolde(new BigDecimal("6000.000"));
        c.setTauxInteret(new BigDecimal("0.0350"));

        assertEquals(new BigDecimal("17.500"), OperationService.calculerInteretMensuel(c));
    }

    @Test
    @DisplayName("Calcul arrondi au millime : 1 234,567 × 4 % / 12 = 4,115")
    void calculArrondi() {
        Compte c = new Compte();
        c.setSolde(new BigDecimal("1234.567"));
        c.setTauxInteret(new BigDecimal("0.0400"));

        assertEquals(new BigDecimal("4.115"), OperationService.calculerInteretMensuel(c));
    }

    @Test
    @DisplayName("Les intérêts sont crédités et enregistrés comme opération INTERET")
    void versementCrediteEtEnregistre() throws Exception {
        Client client = donnees.creerClient();
        Compte epargne = donnees.creerEpargne(client, "6000", "0.035");

        List<Operation> versements = service.verserInterets(List.of(recharger(epargne)), YearMonth.now());

        assertEquals(1, versements.size());
        assertEquals(TypeOperation.INTERET, versements.get(0).getType());
        assertEquals(new BigDecimal("6017.500"), donnees.solde(epargne.getId()));
    }

    @Test
    @DisplayName("Les intérêts ne sont jamais versés deux fois le même mois")
    void pasDeDoubleVersement() throws Exception {
        Compte epargne = donnees.creerEpargne(donnees.creerClient(), "6000", "0.035");
        service.verserInterets(List.of(recharger(epargne)), YearMonth.now());

        List<Operation> secondPassage = service.verserInterets(List.of(recharger(epargne)), YearMonth.now());

        assertTrue(secondPassage.isEmpty());
        assertEquals(new BigDecimal("6017.500"), donnees.solde(epargne.getId()));
    }

    @Test
    @DisplayName("Comptes courants, comptes bloqués et soldes nuls ne reçoivent rien")
    void comptesNonEligibles() throws Exception {
        Client client = donnees.creerClient();
        Compte courant = donnees.creerCourant(client, "5000", "0");
        Compte bloque = donnees.creerCompte(client, TypeCompte.EPARGNE, "5000", "0", "0.04", StatutCompte.BLOQUE);
        Compte vide = donnees.creerEpargne(client, "0", "0.04");

        List<Operation> versements = service.verserInterets(
                List.of(recharger(courant), recharger(bloque), recharger(vide)), YearMonth.now());

        assertTrue(versements.isEmpty());
        assertEquals(new BigDecimal("5000.000"), donnees.solde(bloque.getId()));
    }

    private Compte recharger(Compte c) throws Exception {
        return new CompteDaoJdbc().trouverParId(c.getId());
    }
}
