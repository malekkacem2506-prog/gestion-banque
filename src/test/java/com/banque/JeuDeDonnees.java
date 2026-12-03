package com.banque;

import com.banque.dao.AgenceDaoJdbc;
import com.banque.dao.ClientDaoJdbc;
import com.banque.dao.CompteDaoJdbc;
import com.banque.dao.TitulaireCompteDaoJdbc;
import com.banque.dao.UtilisateurDaoJdbc;
import com.banque.modele.Agence;
import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.Role;
import com.banque.modele.StatutCompte;
import com.banque.modele.TitulaireCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.Utilisateur;
import com.banque.util.ConnexionBD;
import com.banque.util.MotDePasseUtil;
import org.junit.jupiter.api.Assumptions;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Crée des données de test isolées (agence, clients, comptes) puis les supprime après chaque test.
 * Ainsi les tests ne modifient jamais les données de démonstration de donnees_test.sql.
 *
 * <p>Si MySQL n'est pas disponible, les tests qui en ont besoin sont <b>ignorés</b> (et non en échec).</p>
 */
public class JeuDeDonnees {

    /** Compteur pour générer des CIN, emails et numéros uniques ; les CIN de test commencent par 9. */
    private static final AtomicInteger COMPTEUR = new AtomicInteger((int) (System.nanoTime() % 1_000_000));

    private final List<Integer> agences = new ArrayList<>();
    private final List<Integer> clients = new ArrayList<>();
    private final List<Integer> comptes = new ArrayList<>();
    private final List<Integer> utilisateurs = new ArrayList<>();

    private Agence agence;

    /** Ignore le test si la base n'est pas joignable (ex. : machine sans MySQL). */
    public static void exigerBaseDeDonnees() {
        boolean disponible;
        try {
            disponible = ConnexionBD.getInstance().getConnexion().isValid(2);
        } catch (SQLException | IllegalStateException e) {
            disponible = false;
        }
        Assumptions.assumeTrue(disponible, "MySQL indisponible : test ignoré");
    }

    private static int suivant() {
        return COMPTEUR.incrementAndGet() % 10_000_000;
    }

    /** Agence de test (créée à la demande, une seule par jeu de données). */
    public Agence agence() throws SQLException {
        if (agence == null) {
            agence = new Agence(0, "T" + String.format("%07d", suivant()), "Agence de test", "Sousse");
            new AgenceDaoJdbc().ajouter(agence);
            agences.add(agence.getId());
        }
        return agence;
    }

    public Client creerClient() throws SQLException {
        int n = suivant();
        Client c = new Client("9" + String.format("%07d", n), "Test", "Client" + n,
                "test" + n + "@test.tn", "20000000", "Adresse de test", LocalDate.of(1990, 1, 1));
        new ClientDaoJdbc().ajouter(c);
        clients.add(c.getId());
        return c;
    }

    /** Crée un utilisateur CLIENT avec un mot de passe connu, lié au client donné. */
    public Utilisateur creerUtilisateur(Client client, String motDePasse) throws SQLException {
        Utilisateur u = new Utilisateur("test" + suivant(), MotDePasseUtil.hacher(motDePasse), Role.CLIENT,
                client.getId());
        new UtilisateurDaoJdbc().ajouter(u);
        utilisateurs.add(u.getId());
        return u;
    }

    public Compte creerCourant(Client titulaire, String solde, String decouvert) throws SQLException {
        return creerCompte(titulaire, TypeCompte.COURANT, solde, decouvert, "0", StatutCompte.ACTIF);
    }

    public Compte creerEpargne(Client titulaire, String solde, String taux) throws SQLException {
        return creerCompte(titulaire, TypeCompte.EPARGNE, solde, "0", taux, StatutCompte.ACTIF);
    }

    /** Crée un compte avec un solde initial donné (directement en base : uniquement pour préparer les tests). */
    public Compte creerCompte(Client titulaire, TypeCompte type, String solde, String decouvert, String taux,
                              StatutCompte statut) throws SQLException {
        Compte c = new Compte();
        c.setNumero("TST-" + String.format("%08d", suivant()));
        c.setType(type);
        c.setSolde(new BigDecimal(solde));
        c.setDecouvertAutorise(new BigDecimal(decouvert));
        c.setTauxInteret(new BigDecimal(taux));
        c.setStatut(statut);
        c.setIdAgence(agence().getId());
        new CompteDaoJdbc().ajouter(c);
        comptes.add(c.getId());
        new TitulaireCompteDaoJdbc().ajouter(new TitulaireCompte(titulaire.getId(), c.getId()));
        return c;
    }

    /** Pour les comptes créés par l'application elle-même pendant un test (ouvrirCompte…). */
    public void suivreCompte(int idCompte) {
        comptes.add(idCompte);
    }

    public void suivreClient(int idClient) {
        clients.add(idClient);
    }

    /** Relit le solde actuel en base. */
    public BigDecimal solde(int idCompte) throws SQLException {
        return new CompteDaoJdbc().trouverParId(idCompte).getSolde();
    }

    /** Supprime tout ce qui a été créé, dans l'ordre imposé par les clés étrangères. */
    public void nettoyer() throws SQLException {
        Connection cx = ConnexionBD.getInstance().getConnexion();
        for (int id : comptes) {
            executer(cx, "DELETE FROM operation WHERE id_compte_source = ? OR id_compte_destination = ?", id, id);
        }
        for (int id : utilisateurs) {
            executer(cx, "DELETE FROM utilisateur WHERE id = ?", id);
        }
        for (int id : comptes) {
            executer(cx, "DELETE FROM compte WHERE id = ?", id);          // titulaires supprimés en cascade
        }
        for (int id : clients) {
            executer(cx, "DELETE FROM titulaire_compte WHERE id_client = ?", id);
            executer(cx, "DELETE FROM client WHERE id = ?", id);           // utilisateur supprimé en cascade
        }
        for (int id : agences) {
            executer(cx, "DELETE FROM agence WHERE id = ?", id);
        }
    }

    private static void executer(Connection cx, String sql, int... ids) throws SQLException {
        try (PreparedStatement ps = cx.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) {
                ps.setInt(i + 1, ids[i]);
            }
            ps.executeUpdate();
        }
    }
}
