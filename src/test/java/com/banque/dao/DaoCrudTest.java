package com.banque.dao;

import com.banque.JeuDeDonnees;
import com.banque.modele.Agence;
import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.Operation;
import com.banque.modele.Role;
import com.banque.modele.StatutCompte;
import com.banque.modele.TitulaireCompte;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vérifie le CRUD (créer, lire, modifier, supprimer) de chaque DAO sur la vraie base. */
@DisplayName("DAO — CRUD de chaque table")
class DaoCrudTest {

    private final JeuDeDonnees donnees = new JeuDeDonnees();

    @BeforeAll
    static void base() {
        JeuDeDonnees.exigerBaseDeDonnees();
    }

    @AfterEach
    void nettoyer() throws SQLException {
        donnees.nettoyer();
    }

    @Test
    void crudAgence() throws SQLException {
        AgenceDao dao = new AgenceDaoJdbc();
        Agence a = new Agence(0, "ZZ" + (System.nanoTime() % 100000), "Agence CRUD", "Sfax");
        dao.ajouter(a);
        assertTrue(a.getId() > 0);

        a.setVille("Gabès");
        assertTrue(dao.modifier(a));
        assertEquals("Gabès", dao.trouverParId(a.getId()).getVille());
        assertEquals(a, dao.trouverParCode(a.getCode()));

        assertTrue(dao.supprimer(a.getId()));
        assertNull(dao.trouverParId(a.getId()));
    }

    @Test
    void crudClient() throws SQLException {
        ClientDao dao = new ClientDaoJdbc();
        Client c = donnees.creerClient();
        assertNotNull(dao.trouverParId(c.getId()).getDateCreation(), "date_creation remplie par MySQL");

        c.setAdresse("Nouvelle adresse");
        assertTrue(dao.modifier(c));
        assertEquals("Nouvelle adresse", dao.trouverParCin(c.getCin()).getAdresse());
        assertEquals(c, dao.trouverParEmail(c.getEmail()));

        assertTrue(dao.supprimer(c.getId()));
        assertNull(dao.trouverParId(c.getId()));
    }

    @Test
    void crudCompteEtTitulaires() throws SQLException {
        CompteDao dao = new CompteDaoJdbc();
        TitulaireCompteDao titulaires = new TitulaireCompteDaoJdbc();
        Client c1 = donnees.creerClient();
        Client c2 = donnees.creerClient();
        Compte compte = donnees.creerCourant(c1, "100", "200");

        titulaires.ajouter(new TitulaireCompte(c2.getId(), compte.getId()));
        assertEquals(2, titulaires.compterTitulaires(compte.getId()));
        assertTrue(titulaires.estTitulaire(c2.getId(), compte.getId()));
        assertTrue(dao.trouverParId(compte.getId()).getTitulaires().contains(c2.getPrenom()));
        assertEquals(1, dao.trouverParClient(c2.getId()).size());

        compte.setDecouvertAutorise(new BigDecimal("300.000"));
        assertTrue(dao.modifier(compte));
        assertTrue(dao.modifierSolde(compte.getId(), new BigDecimal("-50")));
        assertTrue(dao.modifierStatut(compte.getId(), StatutCompte.BLOQUE));
        Compte relu = dao.trouverParNumero(compte.getNumero());
        assertEquals(new BigDecimal("300.000"), relu.getDecouvertAutorise());
        assertEquals(new BigDecimal("50.000"), relu.getSolde());
        assertEquals(StatutCompte.BLOQUE, relu.getStatut());

        assertTrue(titulaires.supprimer(c2.getId(), compte.getId()));
        assertFalse(titulaires.estTitulaire(c2.getId(), compte.getId()));
        assertTrue(dao.supprimer(compte.getId()));
        assertNull(dao.trouverParId(compte.getId()));
    }

    @Test
    void crudOperation() throws SQLException {
        OperationDao dao = new OperationDaoJdbc();
        Compte compte = donnees.creerCourant(donnees.creerClient(), "0", "0");
        Operation op = new Operation(TypeOperation.DEPOT, new BigDecimal("12.345"), LocalDateTime.now(),
                compte.getId(), null, "Test CRUD");
        dao.ajouter(op);

        Operation relue = dao.trouverParId(op.getId());
        assertEquals(new BigDecimal("12.345"), relue.getMontant());
        assertEquals(compte.getNumero(), relue.getNumeroCompteSource());
        assertNull(relue.getIdCompteDestination());

        op.setLibelle("Libellé modifié");
        assertTrue(dao.modifier(op));
        assertEquals("Libellé modifié", dao.trouverParId(op.getId()).getLibelle());
        assertTrue(dao.supprimer(op.getId()));
        assertNull(dao.trouverParId(op.getId()));
    }

    @Test
    void crudUtilisateur() throws SQLException {
        UtilisateurDao dao = new UtilisateurDaoJdbc();
        Client c = donnees.creerClient();
        Utilisateur u = donnees.creerUtilisateur(c, "secret123");

        assertEquals(u.getId(), dao.trouverParLogin(u.getLogin()).getId());
        assertEquals(u.getId(), dao.trouverParClient(c.getId()).getId());
        assertEquals(Role.CLIENT, dao.trouverParId(u.getId()).getRole());

        u.setLogin(u.getLogin() + "x");
        assertTrue(dao.modifier(u));
        assertTrue(dao.modifierMotDePasse(u.getId(), "$2a$10$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234"));
        assertNotNull(dao.trouverParLogin(u.getLogin()));
        assertTrue(dao.supprimer(u.getId()));
        assertNull(dao.trouverParId(u.getId()));
    }
}
