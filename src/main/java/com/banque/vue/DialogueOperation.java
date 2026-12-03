package com.banque.vue;

import com.banque.modele.Compte;
import com.banque.modele.TypeOperation;
import com.banque.modele.Utilisateur;
import com.banque.service.OperationService;
import com.banque.util.FormatUtil;
import com.banque.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Window;
import java.math.BigDecimal;

/** Opération au guichet (administrateur) sur un compte : dépôt, retrait ou virement. */
public class DialogueOperation extends JDialog {

    /** Taille maximale du libellé (colonne operation.libelle VARCHAR(150)). */
    static final int LIBELLE_MAX = 150;

    private final OperationService service = new OperationService();
    private final Compte compte;
    private final TypeOperation type;
    private final Utilisateur acteur;
    private boolean enregistre = false;

    private final JTextField montant = new JTextField(14);
    private final JTextField destination = new JTextField(14);
    private final JTextField libelle = new JTextField(24);

    public DialogueOperation(Window parent, Compte compte, TypeOperation type, Utilisateur acteur) {
        super(parent, type.getLibelle() + " — compte " + compte.getNumero(), ModalityType.APPLICATION_MODAL);
        this.compte = compte;
        this.type = type;
        this.acteur = acteur;

        JLabel solde = new JLabel(FormatUtil.montant(compte.getSolde()) + "   (" + compte.getStatut() + ")");
        JPanel formulaire = type == TypeOperation.VIREMENT
                ? OutilsVue.formulaire(new String[]{"Solde actuel :", "Montant (TND) :", "Compte destinataire :", "Libellé :"},
                new JComponent[]{solde, montant, destination, libelle})
                : OutilsVue.formulaire(new String[]{"Solde actuel :", "Montant (TND) :", "Libellé :"},
                new JComponent[]{solde, montant, libelle});

        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contenu.add(formulaire, BorderLayout.CENTER);
        contenu.add(OutilsVue.barre(OutilsVue.bouton("Valider", e -> valider()),
                OutilsVue.bouton("Annuler", e -> dispose())), BorderLayout.SOUTH);
        setContentPane(contenu);
        pack();
        setLocationRelativeTo(parent);
    }

    public boolean estEnregistre() {
        return enregistre;
    }

    private void valider() {
        BigDecimal somme = ValidationUtil.lireMontant(montant.getText());
        if (!ValidationUtil.montantValide(somme)) {
            OutilsVue.erreur(this, "Le montant doit être un nombre positif (3 décimales au plus), ex. 150,500.");
            return;
        }
        if (libelle.getText().length() > LIBELLE_MAX) {
            OutilsVue.erreur(this, "Le libellé ne doit pas dépasser " + LIBELLE_MAX + " caractères.");
            return;
        }
        boolean ok = switch (type) {
            case DEPOT -> OutilsVue.executer(this, () -> service.effectuerDepot(compte.getId(), somme, libelle.getText()));
            case RETRAIT -> OutilsVue.executer(this, () -> service.effectuerRetrait(compte.getId(), somme, libelle.getText()));
            case VIREMENT -> OutilsVue.confirmer(this, "Confirmer le virement de " + FormatUtil.montant(somme)
                    + "\ndu compte " + compte.getNumero() + " vers le compte " + destination.getText().trim() + " ?")
                    && OutilsVue.executer(this, () -> service.effectuerVirement(acteur, compte.getId(),
                    destination.getText(), somme, libelle.getText()));
            default -> false;
        };
        if (ok) {
            enregistre = true;
            OutilsVue.info(this, type.getLibelle() + " de " + FormatUtil.montant(somme) + " effectué.");
            dispose();
        }
    }
}
