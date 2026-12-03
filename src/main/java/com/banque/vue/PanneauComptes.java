package com.banque.vue;

import com.banque.modele.Agence;
import com.banque.modele.Compte;
import com.banque.modele.Operation;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import com.banque.service.AgenceService;
import com.banque.service.CompteService;
import com.banque.service.OperationService;
import com.banque.util.FormatUtil;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Onglet « Comptes » (administrateur) : filtres (type, statut, agence), tri par solde,
 * ouverture, titulaires, opérations au guichet, blocage, fermeture, intérêts.
 */
public class PanneauComptes extends JPanel implements Rafraichissable {

    private static final int COLONNE_SOLDE = 4;

    private final CompteService compteService = new CompteService();
    private final OperationService operationService = new OperationService();
    private final AgenceService agenceService = new AgenceService();
    private final Utilisateur administrateur;

    private final JComboBox<Object> filtreType = OutilsVue.comboFiltre(TypeCompte.values());
    private final JComboBox<Object> filtreStatut = OutilsVue.comboFiltre(StatutCompte.values());
    private final JComboBox<Object> filtreAgence = OutilsVue.comboFiltre();
    private final DefaultTableModel modele = OutilsVue.modele(
            new String[]{"Numéro", "Type", "Titulaire(s)", "Agence", "Solde (TND)", "Découvert autorisé",
                    "Taux annuel", "Statut", "Ouvert le"},
            new Class<?>[]{String.class, TypeCompte.class, String.class, String.class, BigDecimal.class,
                    BigDecimal.class, String.class, StatutCompte.class, LocalDate.class});
    private final JTable table = OutilsVue.table(modele);
    private final JLabel resume = new JLabel();
    private List<Compte> comptes = new ArrayList<>();

    public PanneauComptes(Utilisateur administrateur) {
        super(new BorderLayout());
        this.administrateur = administrateur;

        add(OutilsVue.barre(new JLabel("Type :"), filtreType, new JLabel("Statut :"), filtreStatut,
                new JLabel("Agence :"), filtreAgence,
                OutilsVue.bouton("Filtrer", e -> rafraichir()),
                OutilsVue.bouton("Réinitialiser", e -> {
                    filtreType.setSelectedIndex(0);
                    filtreStatut.setSelectedIndex(0);
                    filtreAgence.setSelectedIndex(0);
                    rafraichir();
                }),
                OutilsVue.bouton("Trier par solde ↓", e -> trierParSolde())), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel boutons = new JPanel();
        boutons.setLayout(new BoxLayout(boutons, BoxLayout.Y_AXIS));
        boutons.add(OutilsVue.barre(
                OutilsVue.bouton("Ouvrir un compte", e -> ouvrir()),
                OutilsVue.bouton("Modifier", e -> modifier()),
                OutilsVue.bouton("Titulaires…", e -> titulaires()),
                new JLabel("   Guichet :"),
                OutilsVue.bouton("Dépôt", e -> operation(TypeOperation.DEPOT)),
                OutilsVue.bouton("Retrait", e -> operation(TypeOperation.RETRAIT)),
                OutilsVue.bouton("Virement", e -> operation(TypeOperation.VIREMENT))));
        boutons.add(OutilsVue.barre(
                OutilsVue.bouton("Bloquer", e -> changerStatut("bloquer")),
                OutilsVue.bouton("Débloquer", e -> changerStatut("debloquer")),
                OutilsVue.bouton("Fermer le compte", e -> changerStatut("fermer")),
                OutilsVue.bouton("Supprimer", e -> supprimer()),
                new JLabel("   "),
                OutilsVue.bouton("Verser les intérêts du mois", e -> verserInterets()),
                resume));
        add(boutons, BorderLayout.SOUTH);

        chargerAgences();
        rafraichir();
    }

    private void chargerAgences() {
        OutilsVue.executer(this, () -> {
            Object choix = filtreAgence.getSelectedItem();
            filtreAgence.removeAllItems();
            filtreAgence.addItem(OutilsVue.TOUS);
            for (Agence a : agenceService.lister()) {
                filtreAgence.addItem(a);
            }
            filtreAgence.setSelectedItem(choix != null ? choix : OutilsVue.TOUS);
        });
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            TypeCompte type = OutilsVue.valeurFiltre(filtreType);
            StatutCompte statut = OutilsVue.valeurFiltre(filtreStatut);
            Agence agence = OutilsVue.valeurFiltre(filtreAgence);
            comptes = compteService.filtrer(type, statut, agence == null ? null : agence.getId());

            modele.setRowCount(0);
            BigDecimal total = BigDecimal.ZERO;
            for (Compte c : comptes) {
                modele.addRow(new Object[]{c.getNumero(), c.getType(), c.getTitulaires(), c.getCodeAgence(),
                        c.getSolde(), c.getDecouvertAutorise(),
                        c.getType() == TypeCompte.EPARGNE ? FormatUtil.pourcentage(c.getTauxInteret()) : "—",
                        c.getStatut(), c.getDateOuverture()});
                total = total.add(c.getSolde());
            }
            resume.setText("   " + comptes.size() + " compte(s) — total des soldes : " + FormatUtil.montant(total));
        });
    }

    /** Tri décroissant par solde (équivaut à cliquer deux fois sur l'en-tête « Solde »). */
    private void trierParSolde() {
        table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(COLONNE_SOLDE, SortOrder.DESCENDING)));
    }

    private Compte compteSelectionne() {
        int ligne = OutilsVue.ligneSelectionnee(table);
        if (ligne < 0) {
            OutilsVue.erreur(this, "Veuillez sélectionner un compte dans la liste.");
            return null;
        }
        return comptes.get(ligne);
    }

    private void ouvrir() {
        DialogueCompte dialogue = new DialogueCompte(SwingUtilities.getWindowAncestor(this), null);
        dialogue.setVisible(true);
        if (dialogue.estEnregistre()) {
            rafraichir();
        }
    }

    private void modifier() {
        Compte compte = compteSelectionne();
        if (compte != null) {
            DialogueCompte dialogue = new DialogueCompte(SwingUtilities.getWindowAncestor(this), compte);
            dialogue.setVisible(true);
            if (dialogue.estEnregistre()) {
                rafraichir();
            }
        }
    }

    private void titulaires() {
        Compte compte = compteSelectionne();
        if (compte != null) {
            new DialogueTitulaires(SwingUtilities.getWindowAncestor(this), compte).setVisible(true);
            rafraichir();
        }
    }

    private void operation(TypeOperation type) {
        Compte compte = compteSelectionne();
        if (compte != null) {
            DialogueOperation dialogue = new DialogueOperation(SwingUtilities.getWindowAncestor(this),
                    compte, type, administrateur);
            dialogue.setVisible(true);
            if (dialogue.estEnregistre()) {
                rafraichir();
            }
        }
    }

    private void changerStatut(String action) {
        Compte compte = compteSelectionne();
        if (compte == null) {
            return;
        }
        boolean ok = switch (action) {
            case "bloquer" -> OutilsVue.confirmer(this, "Bloquer le compte " + compte.getNumero() + " ?\n"
                    + "Plus aucune opération ne sera possible tant qu'il ne sera pas débloqué.")
                    && OutilsVue.executer(this, () -> compteService.bloquer(compte.getId()));
            case "debloquer" -> OutilsVue.executer(this, () -> compteService.debloquer(compte.getId()));
            default -> OutilsVue.confirmer(this, "Fermer définitivement le compte " + compte.getNumero() + " ?")
                    && OutilsVue.executer(this, () -> compteService.fermer(compte.getId()));
        };
        if (ok) {
            rafraichir();
        }
    }

    private void supprimer() {
        Compte compte = compteSelectionne();
        if (compte != null && OutilsVue.confirmer(this, "Supprimer définitivement le compte "
                + compte.getNumero() + " ?\n(Possible uniquement s'il n'a aucune opération.)")) {
            if (OutilsVue.executer(this, () -> compteService.supprimer(compte.getId()))) {
                rafraichir();
            }
        }
    }

    /** Règle 5 : intérêts mensuels sur les comptes épargne actifs. */
    private void verserInterets() {
        if (!OutilsVue.confirmer(this, "Verser les intérêts du mois sur tous les comptes épargne actifs ?\n"
                + "(intérêt = solde × taux annuel / 12 ; un compte déjà crédité ce mois-ci est ignoré)")) {
            return;
        }
        OutilsVue.executer(this, () -> {
            List<Operation> versements = operationService.verserInteretsDuMois();
            BigDecimal total = versements.stream().map(Operation::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
            OutilsVue.info(this, versements.isEmpty()
                    ? "Aucun intérêt à verser : les intérêts de ce mois ont déjà été versés."
                    : versements.size() + " compte(s) crédité(s), total versé : " + FormatUtil.montant(total) + ".");
            rafraichir();
        });
    }
}
