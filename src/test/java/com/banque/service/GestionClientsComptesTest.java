package com.banque.service;

import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.CritereOperation;
import com.banque.modele.Operation;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.Utilisateur;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Gestion des clients et des comptes : validations, comptes joints, confidentialité. */
@DisplayName("Gestion des clients et des comptes")
class GestionClientsComptesTest extends TestServiceBase {

    private final ClientService clients = new ClientService();
    private final CompteService comptes = new CompteService();
    private final OperationService operations = new OperationService();

    @Test
    @DisplayName("Validation des saisies client : CIN, email, téléphone, majorité")
    void validationClient() {
        assertThrows(RegleMetierException.class, () -> clients.ajouter(client("1234567", "a@b.tn", "22123456",
                LocalDate.of(1990, 1, 1)), null, null));
        assertThrows(RegleMetierException.class, () -> clients.ajouter(client("12345678", "pas-un-email", "22123456",
                LocalDate.of(1990, 1, 1)), null, null));
        assertThrows(RegleMetierException.class, () -> clients.ajouter(client("12345678", "a@b.tn", "221234",
                LocalDate.of(1990, 1, 1)), null, null));
        assertThrows(RegleMetierException.class, () -> clients.ajouter(client("12345678", "a@b.tn", "22123456",
                LocalDate.now().minusYears(17)), null, null));
    }

    @Test
    @DisplayName("Deux clients ne peuvent pas avoir la même CIN")
    void cinUnique() throws Exception {
        Client existant = donnees.creerClient();
        Client doublon = client(existant.getCin(), "autre.email@test.tn", "22123456", LocalDate.of(1990, 1, 1));

        RegleMetierException e = assertThrows(RegleMetierException.class, () -> clients.ajouter(doublon, null, null));
        assertTrue(e.getMessage().contains("CIN"));
    }

    @Test
    @DisplayName("Recherche par nom, CIN ou email ; une injection SQL ne renvoie rien")
    void recherche() throws Exception {
        Client c = donnees.creerClient();

        assertTrue(clients.rechercher(c.getPrenom()).contains(c));
        assertTrue(clients.rechercher(c.getCin()).contains(c));
        assertTrue(clients.rechercher(c.getEmail().toUpperCase()).contains(c));
        assertTrue(clients.rechercher("' OR 1=1 --").isEmpty());
    }

    @Test
    @DisplayName("Ouverture d'un compte joint à deux titulaires (relation N:M)")
    void compteJoint() throws Exception {
        Client c1 = donnees.creerClient();
        Client c2 = donnees.creerClient();

        Compte compte = comptes.ouvrirCompte(TypeCompte.COURANT, donnees.agence().getId(), new BigDecimal("300"),
                null, List.of(c1.getId(), c2.getId()));
        donnees.suivreCompte(compte.getId());

        assertTrue(compte.getNumero().startsWith(donnees.agence().getCode() + "-"));
        assertEquals(2, comptes.titulaires(compte.getId()).size());
        assertEquals(StatutCompte.ACTIF, compte.getStatut());
        assertEquals(0, compte.getSolde().signum());
    }

    @Test
    @DisplayName("Un compte garde toujours au moins un titulaire")
    void dernierTitulaire() throws Exception {
        Client c = donnees.creerClient();
        Compte compte = donnees.creerCourant(c, "0", "0");

        assertThrows(RegleMetierException.class, () -> comptes.retirerTitulaire(compte.getId(), c.getId()));
    }

    @Test
    @DisplayName("Un compte épargne ne peut pas avoir de découvert, et un taux doit être ≤ 100 %")
    void conditionsSelonLeType() throws Exception {
        Client c = donnees.creerClient();
        Compte epargne = comptes.ouvrirCompte(TypeCompte.EPARGNE, donnees.agence().getId(), new BigDecimal("500"),
                new BigDecimal("0.03"), List.of(c.getId()));
        donnees.suivreCompte(epargne.getId());

        assertEquals(0, epargne.getDecouvertAutorise().signum(), "Le découvert est ignoré pour un compte épargne");
        assertThrows(RegleMetierException.class, () -> comptes.ouvrirCompte(TypeCompte.EPARGNE,
                donnees.agence().getId(), null, new BigDecimal("1.5"), List.of(c.getId())));
    }

    @Test
    @DisplayName("Un compte avec historique ne peut pas être supprimé ; un client titulaire non plus")
    void suppressionsProtegees() throws Exception {
        Client c = donnees.creerClient();
        Compte compte = donnees.creerCourant(c, "0", "0");
        operations.effectuerDepot(compte.getId(), new BigDecimal("10"), null);

        assertThrows(RegleMetierException.class, () -> comptes.supprimer(compte.getId()));
        assertThrows(RegleMetierException.class, () -> clients.supprimer(c.getId()));
    }

    @Test
    @DisplayName("Un client ne voit que ses comptes et ses opérations")
    void confidentialiteDesDonnees() throws Exception {
        Client moi = donnees.creerClient();
        Client autre = donnees.creerClient();
        Compte monCompte = donnees.creerCourant(moi, "100", "0");
        Compte compteAutre = donnees.creerCourant(autre, "100", "0");
        operations.effectuerDepot(compteAutre.getId(), new BigDecimal("50"), null);
        Utilisateur session = donnees.creerUtilisateur(moi, "secret123");

        List<Compte> mesComptes = comptes.mesComptes(session);
        assertEquals(List.of(monCompte), mesComptes);

        List<Operation> mesOperations = operations.rechercherPourClient(session, new CritereOperation());
        assertTrue(mesOperations.isEmpty());

        CritereOperation surLeCompteDeLAutre = new CritereOperation();
        surLeCompteDeLAutre.setIdCompte(compteAutre.getId());
        assertThrows(RegleMetierException.class, () -> operations.rechercherPourClient(session, surLeCompteDeLAutre));
    }

    @Test
    @DisplayName("Un client modifie ses propres coordonnées")
    void modifierMesCoordonnees() throws Exception {
        Client moi = donnees.creerClient();
        Utilisateur session = donnees.creerUtilisateur(moi, "secret123");

        clients.modifierMesCoordonnees(session, "Nouvel.Email" + moi.getId() + "@test.tn", "99887766", "Nouvelle adresse");

        Client relu = clients.trouverParId(moi.getId());
        assertEquals("nouvel.email" + moi.getId() + "@test.tn", relu.getEmail());
        assertEquals("99887766", relu.getTelephone());
        assertThrows(RegleMetierException.class,
                () -> clients.modifierMesCoordonnees(session, "invalide", "99887766", null));
    }

    @Test
    @DisplayName("Filtre des opérations par type et plage de montants")
    void filtreOperations() throws Exception {
        Compte compte = donnees.creerCourant(donnees.creerClient(), "0", "0");
        operations.effectuerDepot(compte.getId(), new BigDecimal("100"), null);
        operations.effectuerDepot(compte.getId(), new BigDecimal("900"), null);
        operations.effectuerRetrait(compte.getId(), new BigDecimal("50"), null);

        CritereOperation critere = new CritereOperation();
        critere.setIdCompte(compte.getId());
        critere.setType(com.banque.modele.TypeOperation.DEPOT);
        critere.setMontantMin(new BigDecimal("500"));
        critere.setDateDebut(LocalDate.now());
        critere.setDateFin(LocalDate.now());

        List<Operation> resultat = operations.rechercher(critere);
        assertEquals(1, resultat.size());
        assertEquals(new BigDecimal("900.000"), resultat.get(0).getMontant());
    }

    private static Client client(String cin, String email, String tel, LocalDate naissance) {
        return new Client(cin, "Nom", "Prenom", email, tel, null, naissance);
    }
}
