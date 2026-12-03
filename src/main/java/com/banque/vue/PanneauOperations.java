package com.banque.vue;

import com.banque.modele.Compte;
import com.banque.modele.CritereOperation;
import com.banque.modele.Operation;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import com.banque.service.CompteService;
import com.banque.service.OperationService;
import com.banque.service.RegleMetierException;
import com.banque.util.ValidationUtil;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Historique des opérations avec filtres (période, type, montant, compte) et tri par date.
 * Utilisé par l'administrateur (toutes les opérations) et par le client (seulement les siennes).
 */
public class PanneauOperations extends JPanel implements Rafraichissable {

    private final OperationService operationService = new OperationService();
    private final CompteService compteService = new CompteService();
    private final Utilisateur utilisateur;

    /** Administrateur : numéro de compte libre. Client : liste de ses propres comptes. */
    private final JTextField filtreNumero = new JTextField(11);
    private final JComboBox<Object> filtreMesComptes = OutilsVue.comboFiltre();
    private final JTextField dateDebut = new JTextField(8);
    private final JTextField dateFin = new JTextField(8);
    private final JComboBox<Object> filtreType = OutilsVue.comboFiltre(TypeOperation.values());
    private final JTextField montantMin = new JTextField(7);
    private final JTextField montantMax = new JTextField(7);

    private final DefaultTableModel modele = OutilsVue.modele(
            new String[]{"Date", "Type", "Montant (TND)", "Compte", "Vers (virement)", "Libellé"},
            new Class<?>[]{LocalDateTime.class, TypeOperation.class, BigDecimal.class, String.class, String.class,
                    String.class});
    private final JTable table = OutilsVue.table(modele);
    private final JLabel compteur = new JLabel();

    public PanneauOperations(Utilisateur utilisateur) {
        super(new BorderLayout());
        this.utilisateur = utilisateur;

        JComponent filtreCompte = utilisateur.estAdmin() ? filtreNumero : filtreMesComptes;
        JPanel filtres = new JPanel();
        filtres.setLayout(new BoxLayout(filtres, BoxLayout.Y_AXIS));
        filtres.add(OutilsVue.barre(new JLabel("Compte :"), filtreCompte,
                new JLabel("Du :"), dateDebut, new JLabel("au :"), dateFin, new JLabel("(jj/mm/aaaa)")));
        filtres.add(OutilsVue.barre(new JLabel("Type :"), filtreType,
                new JLabel("Montant entre :"), montantMin, new JLabel("et"), montantMax,
                OutilsVue.bouton("Filtrer", e -> rafraichir()),
                OutilsVue.bouton("Réinitialiser", e -> reinitialiser())));
        add(filtres, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(OutilsVue.barre(compteur), BorderLayout.SOUTH);

        // Tri initial : les plus récentes en premier (clic sur un en-tête pour changer)
        table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(0, SortOrder.DESCENDING)));
        if (!utilisateur.estAdmin()) {
            chargerMesComptes();
        }
        rafraichir();
    }

    private void chargerMesComptes() {
        OutilsVue.executer(this, () -> {
            Object choix = filtreMesComptes.getSelectedItem();
            filtreMesComptes.removeAllItems();
            filtreMesComptes.addItem(OutilsVue.TOUS);
            for (Compte c : compteService.mesComptes(utilisateur)) {
                filtreMesComptes.addItem(c);
            }
            filtreMesComptes.setSelectedItem(choix != null ? choix : OutilsVue.TOUS);
        });
    }

    private void reinitialiser() {
        filtreNumero.setText("");
        filtreMesComptes.setSelectedIndex(0);
        dateDebut.setText("");
        dateFin.setText("");
        filtreType.setSelectedIndex(0);
        montantMin.setText("");
        montantMax.setText("");
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            CritereOperation critere = lireCriteres();
            List<Operation> operations = utilisateur.estAdmin()
                    ? operationService.rechercher(critere)
                    : operationService.rechercherPourClient(utilisateur, critere);
            modele.setRowCount(0);
            for (Operation op : operations) {
                modele.addRow(new Object[]{op.getDateOperation(), op.getType(), op.getMontant(),
                        op.getNumeroCompteSource(), op.getNumeroCompteDestination(), op.getLibelle()});
            }
            compteur.setText(operations.size() + " opération(s)");
        });
    }

    /** Convertit les champs de filtre en critères ; refuse les saisies mal formées. */
    private CritereOperation lireCriteres() throws RegleMetierException {
        CritereOperation critere = new CritereOperation();

        if (utilisateur.estAdmin()) {
            if (!ValidationUtil.estVide(filtreNumero.getText())) {
                Compte compte = compteService.trouverParNumero(filtreNumero.getText());
                if (compte == null) {
                    throw new RegleMetierException("Aucun compte ne porte le numéro « " + filtreNumero.getText().trim() + " ».");
                }
                critere.setIdCompte(compte.getId());
            }
        } else {
            Compte compte = OutilsVue.valeurFiltre(filtreMesComptes);
            critere.setIdCompte(compte == null ? null : compte.getId());
        }

        critere.setDateDebut(lireDate(dateDebut, "de début"));
        critere.setDateFin(lireDate(dateFin, "de fin"));
        if (critere.getDateDebut() != null && critere.getDateFin() != null
                && critere.getDateDebut().isAfter(critere.getDateFin())) {
            throw new RegleMetierException("La date de début doit précéder la date de fin.");
        }
        critere.setType(OutilsVue.valeurFiltre(filtreType));
        critere.setMontantMin(lireMontant(montantMin, "minimum"));
        critere.setMontantMax(lireMontant(montantMax, "maximum"));
        return critere;
    }

    private static LocalDate lireDate(JTextField champ, String nom) throws RegleMetierException {
        if (ValidationUtil.estVide(champ.getText())) {
            return null;
        }
        LocalDate date = ValidationUtil.lireDate(champ.getText());
        if (date == null) {
            throw new RegleMetierException("La date " + nom + " doit être au format jj/mm/aaaa.");
        }
        return date;
    }

    private static BigDecimal lireMontant(JTextField champ, String nom) throws RegleMetierException {
        if (ValidationUtil.estVide(champ.getText())) {
            return null;
        }
        BigDecimal montant = ValidationUtil.lireMontant(champ.getText());
        if (montant == null || montant.signum() < 0) {
            throw new RegleMetierException("Le montant " + nom + " doit être un nombre positif.");
        }
        return montant;
    }
}
