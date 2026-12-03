package com.banque.vue;

import com.banque.modele.Statistiques;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.TypeOperation;
import com.banque.service.StatistiqueService;
import com.banque.util.FormatUtil;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;

/** Onglet « Statistiques » (administrateur) : chiffres clés et volume des opérations. */
public class PanneauStatistiques extends JPanel implements Rafraichissable {

    private final StatistiqueService service = new StatistiqueService();

    private final JLabel clients = valeur();
    private final JLabel agences = valeur();
    private final JLabel comptes = valeur();
    private final JLabel repartition = valeur();
    private final JLabel encoursCourant = valeur();
    private final JLabel encoursEpargne = valeur();
    private final JLabel encoursTotal = valeur();
    private final DefaultTableModel modele = OutilsVue.modele(
            new String[]{"Type d'opération", "Nombre", "Montant total (TND)"},
            new Class<?>[]{TypeOperation.class, Integer.class, BigDecimal.class});

    public PanneauStatistiques() {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel cartes = new JPanel(new GridLayout(2, 4, 10, 10));
        cartes.add(carte("Clients", clients));
        cartes.add(carte("Agences", agences));
        cartes.add(carte("Comptes", comptes));
        cartes.add(carte("Actifs / bloqués / fermés", repartition));
        cartes.add(carte("Encours comptes courants", encoursCourant));
        cartes.add(carte("Encours comptes épargne", encoursEpargne));
        cartes.add(carte("Encours total", encoursTotal));
        cartes.add(new JLabel());

        JTable table = OutilsVue.table(modele);
        JScrollPane defilement = new JScrollPane(table);
        defilement.setBorder(BorderFactory.createTitledBorder("Opérations par type (depuis l'ouverture)"));

        add(cartes, BorderLayout.NORTH);
        add(defilement, BorderLayout.CENTER);
        add(OutilsVue.barre(OutilsVue.bouton("Actualiser", e -> rafraichir())), BorderLayout.SOUTH);
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            Statistiques s = service.calculer();
            clients.setText(String.valueOf(s.getNombreClients()));
            agences.setText(String.valueOf(s.getNombreAgences()));
            comptes.setText(String.valueOf(s.getNombreComptes()));
            repartition.setText(s.getComptesParStatut().get(StatutCompte.ACTIF) + " / "
                    + s.getComptesParStatut().get(StatutCompte.BLOQUE) + " / "
                    + s.getComptesParStatut().get(StatutCompte.FERME));
            encoursCourant.setText(FormatUtil.montant(s.getEncoursParType().get(TypeCompte.COURANT)));
            encoursEpargne.setText(FormatUtil.montant(s.getEncoursParType().get(TypeCompte.EPARGNE)));
            encoursTotal.setText(FormatUtil.montant(s.getEncoursTotal()));

            modele.setRowCount(0);
            for (TypeOperation type : TypeOperation.values()) {
                modele.addRow(new Object[]{type, s.getNombreOperationsParType().get(type),
                        s.getMontantOperationsParType().get(type)});
            }
        });
    }

    private static JLabel valeur() {
        JLabel label = new JLabel("—", SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 18f));
        label.setForeground(OutilsVue.COULEUR_PRINCIPALE);
        return label;
    }

    private static JPanel carte(String titre, JLabel valeur) {
        JPanel carte = new JPanel(new BorderLayout());
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 205, 215)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        carte.add(new JLabel(titre, SwingConstants.CENTER), BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }
}
