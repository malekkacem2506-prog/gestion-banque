package com.banque.vue;

import com.banque.modele.Agence;
import com.banque.service.AgenceService;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** Onglet « Agences » (administrateur) : CRUD des agences. */
public class PanneauAgences extends JPanel implements Rafraichissable {

    private final AgenceService service = new AgenceService();
    private final DefaultTableModel modele = OutilsVue.modele(new String[]{"Code", "Nom", "Ville"},
            new Class<?>[]{String.class, String.class, String.class});
    private final JTable table = OutilsVue.table(modele);
    private List<Agence> agences = new ArrayList<>();

    public PanneauAgences() {
        super(new BorderLayout());
        add(OutilsVue.titre("Agences de la banque"), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(OutilsVue.barre(
                OutilsVue.bouton("Nouvelle agence", e -> editer(null)),
                OutilsVue.bouton("Modifier", e -> {
                    Agence a = selection();
                    if (a != null) {
                        editer(a);
                    }
                }),
                OutilsVue.bouton("Supprimer", e -> supprimer())), BorderLayout.SOUTH);
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            agences = service.lister();
            modele.setRowCount(0);
            for (Agence a : agences) {
                modele.addRow(new Object[]{a.getCode(), a.getNom(), a.getVille()});
            }
        });
    }

    private Agence selection() {
        int ligne = OutilsVue.ligneSelectionnee(table);
        if (ligne < 0) {
            OutilsVue.erreur(this, "Veuillez sélectionner une agence.");
            return null;
        }
        return agences.get(ligne);
    }

    /** Formulaire dans une boîte de dialogue ; réaffiché tant que la saisie est refusée. */
    private void editer(Agence existante) {
        JTextField code = new JTextField(existante == null ? "" : existante.getCode(), 15);
        JTextField nom = new JTextField(existante == null ? "" : existante.getNom(), 15);
        JTextField ville = new JTextField(existante == null ? "" : existante.getVille(), 15);
        JPanel formulaire = OutilsVue.formulaire(new String[]{"Code :", "Nom :", "Ville :"},
                new JComponent[]{code, nom, ville});
        String titre = existante == null ? "Nouvelle agence" : "Modifier l'agence";

        boolean termine = false;
        while (!termine) {
            if (JOptionPane.showConfirmDialog(this, formulaire, titre, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
                return;
            }
            Agence a = new Agence(existante == null ? 0 : existante.getId(), code.getText(), nom.getText(), ville.getText());
            termine = OutilsVue.executer(this, () -> {
                if (existante == null) {
                    service.ajouter(a);
                } else {
                    service.modifier(a);
                }
            });
        }
        rafraichir();
    }

    private void supprimer() {
        Agence a = selection();
        if (a != null && OutilsVue.confirmer(this, "Supprimer l'agence " + a + " ?")
                && OutilsVue.executer(this, () -> service.supprimer(a.getId()))) {
            rafraichir();
        }
    }
}
