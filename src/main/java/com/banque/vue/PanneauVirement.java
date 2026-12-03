package com.banque.vue;

import com.banque.modele.Compte;
import com.banque.modele.Operation;
import com.banque.modele.Utilisateur;
import com.banque.service.CompteService;
import com.banque.service.OperationService;
import com.banque.util.FormatUtil;
import com.banque.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;

/**
 * Onglet « Effectuer un virement » (client). Le compte à débiter est choisi parmi SES comptes
 * (y compris bloqués : le service refusera l'opération avec un message clair).
 */
public class PanneauVirement extends JPanel implements Rafraichissable {

    private final OperationService operationService = new OperationService();
    private final CompteService compteService = new CompteService();
    private final Utilisateur client;

    private final JComboBox<Compte> source = new JComboBox<>();
    private final JLabel soldeSource = new JLabel();
    private final JTextField destination = new JTextField(16);
    private final JTextField montant = new JTextField(16);
    private final JTextField libelle = new JTextField(28);

    public PanneauVirement(Utilisateur client) {
        super(new BorderLayout());
        this.client = client;
        source.addActionListener(e -> afficherSolde());

        JPanel formulaire = OutilsVue.formulaire(
                new String[]{"Compte à débiter :", "Solde :", "Numéro du compte destinataire :", "Montant (TND) :",
                        "Libellé (facultatif) :", ""},
                new JComponent[]{source, soldeSource, destination, montant, libelle,
                        OutilsVue.bouton("Effectuer le virement", e -> virer())});
        formulaire.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // FlowLayout garde le formulaire à sa largeur naturelle au lieu de l'étirer sur toute la fenêtre
        JPanel centre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        centre.add(formulaire);
        add(OutilsVue.titre("Nouveau virement"), BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
        add(new JLabel("  Exemple de numéro de compte : SOU-000013. Le virement est exécuté immédiatement "
                + "et en une seule transaction."), BorderLayout.SOUTH);
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            Compte choix = (Compte) source.getSelectedItem();
            source.removeAllItems();
            for (Compte c : compteService.mesComptes(client)) {
                source.addItem(c);
            }
            if (choix != null) {
                source.setSelectedItem(choix);
            }
            afficherSolde();
        });
    }

    private void afficherSolde() {
        Compte c = (Compte) source.getSelectedItem();
        soldeSource.setText(c == null ? "" : FormatUtil.montant(c.getSolde())
                + "   (découvert autorisé : " + FormatUtil.montant(c.getDecouvertAutorise()) + ")");
    }

    private void virer() {
        Compte compteSource = (Compte) source.getSelectedItem();
        if (compteSource == null) {
            OutilsVue.erreur(this, "Vous n'avez aucun compte.");
            return;
        }
        if (ValidationUtil.estVide(destination.getText())) {
            OutilsVue.erreur(this, "Veuillez saisir le numéro du compte destinataire.");
            return;
        }
        BigDecimal somme = ValidationUtil.lireMontant(montant.getText());
        if (!ValidationUtil.montantValide(somme)) {
            OutilsVue.erreur(this, "Le montant doit être un nombre positif (3 décimales au plus), ex. 150,500.");
            return;
        }
        if (libelle.getText().length() > DialogueOperation.LIBELLE_MAX) {
            OutilsVue.erreur(this, "Le libellé ne doit pas dépasser " + DialogueOperation.LIBELLE_MAX + " caractères.");
            return;
        }
        if (!OutilsVue.confirmer(this, "Confirmer le virement de " + FormatUtil.montant(somme) + "\ndu compte "
                + compteSource.getNumero() + " vers le compte " + destination.getText().trim().toUpperCase() + " ?")) {
            return;
        }
        OutilsVue.executer(this, () -> {
            Operation op = operationService.effectuerVirement(client, compteSource.getId(), destination.getText(),
                    somme, libelle.getText());
            OutilsVue.info(this, "Virement de " + FormatUtil.montant(op.getMontant()) + " effectué avec succès.");
            montant.setText("");
            libelle.setText("");
            rafraichir();
        });
    }
}
