package com.banque.vue;

import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.Utilisateur;
import com.banque.service.ClientService;
import com.banque.service.CompteService;
import com.banque.service.OperationService;
import com.banque.util.FormatUtil;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.List;

/** Onglet « Mes comptes » (client) : uniquement les comptes dont il est titulaire. */
public class PanneauMesComptes extends JPanel implements Rafraichissable {

    private final CompteService compteService = new CompteService();
    private final Utilisateur client;

    private final JLabel bienvenue = OutilsVue.titre("Mes comptes");
    private final DefaultTableModel modele = OutilsVue.modele(
            new String[]{"Numéro", "Type", "Titulaire(s)", "Agence", "Solde (TND)", "Découvert autorisé",
                    "Taux annuel", "Statut"},
            new Class<?>[]{String.class, TypeCompte.class, String.class, String.class, BigDecimal.class,
                    BigDecimal.class, String.class, StatutCompte.class});
    private final JTable table = OutilsVue.table(modele);
    private final JLabel total = new JLabel();

    public PanneauMesComptes(Utilisateur client) {
        super(new BorderLayout());
        this.client = client;
        add(bienvenue, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bas = new JPanel(new BorderLayout());
        bas.add(OutilsVue.barre(total), BorderLayout.NORTH);
        bas.add(new JLabel("  Plafond journalier des retraits et virements : "
                + FormatUtil.montant(OperationService.PLAFOND_JOURNALIER) + " par compte."), BorderLayout.SOUTH);
        add(bas, BorderLayout.SOUTH);

        OutilsVue.executer(this, () -> {
            Client fiche = new ClientService().maFiche(client);
            bienvenue.setText("Bonjour " + fiche.getNomComplet() + " — vos comptes");
        });
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            List<Compte> comptes = compteService.mesComptes(client);
            modele.setRowCount(0);
            BigDecimal somme = BigDecimal.ZERO;
            for (Compte c : comptes) {
                modele.addRow(new Object[]{c.getNumero(), c.getType(), c.getTitulaires(), c.getCodeAgence(),
                        c.getSolde(), c.getDecouvertAutorise(),
                        c.getType() == TypeCompte.EPARGNE ? FormatUtil.pourcentage(c.getTauxInteret()) : "—",
                        c.getStatut()});
                somme = somme.add(c.getSolde());
            }
            total.setText(comptes.size() + " compte(s) — solde total : " + FormatUtil.montant(somme));
        });
    }
}
