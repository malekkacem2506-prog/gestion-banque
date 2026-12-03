package com.banque.vue;

import com.banque.modele.Agence;
import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.modele.TypeCompte;
import com.banque.service.AgenceService;
import com.banque.service.ClientService;
import com.banque.service.CompteService;
import com.banque.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Ouverture d'un compte (type, agence, conditions, titulaires) ou modification de ses conditions. */
public class DialogueCompte extends JDialog {

    private final CompteService compteService = new CompteService();
    private final Compte compte;           // null = ouverture
    private boolean enregistre = false;

    private final JComboBox<TypeCompte> type = new JComboBox<>(TypeCompte.values());
    private final JComboBox<Agence> agence = new JComboBox<>();
    private final JTextField decouvert = new JTextField("0", 12);
    private final JTextField taux = new JTextField("0", 12);
    private final JList<Client> titulaires = new JList<>();

    public DialogueCompte(Window parent, Compte compte) {
        super(parent, compte == null ? "Ouvrir un compte" : "Modifier le compte " + compte.getNumero(),
                ModalityType.APPLICATION_MODAL);
        this.compte = compte;

        OutilsVue.executer(this, () -> {
            for (Agence a : new AgenceService().lister()) {
                agence.addItem(a);
            }
        });
        type.addActionListener(e -> adapterChampsAuType());

        JPanel contenu = new JPanel(new BorderLayout(0, 8));
        contenu.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contenu.add(OutilsVue.formulaire(
                new String[]{"Type :", "Agence :", "Découvert autorisé (TND) :", "Taux d'intérêt annuel (%) :"},
                new JComponent[]{type, agence, decouvert, taux}), BorderLayout.NORTH);

        if (compte == null) {
            OutilsVue.executer(this, () -> titulaires.setListData(new ClientService().lister().toArray(new Client[0])));
            JScrollPane defilement = new JScrollPane(titulaires);
            defilement.setPreferredSize(new Dimension(380, 170));
            JPanel zone = new JPanel(new BorderLayout());
            zone.setBorder(BorderFactory.createTitledBorder("Titulaire(s)"));
            zone.add(new JLabel("Ctrl + clic pour sélectionner plusieurs titulaires (compte joint)"), BorderLayout.NORTH);
            zone.add(defilement, BorderLayout.CENTER);
            contenu.add(zone, BorderLayout.CENTER);
        } else {
            type.setSelectedItem(compte.getType());
            type.setEnabled(false);                     // le type d'un compte ne change pas
            for (int i = 0; i < agence.getItemCount(); i++) {
                if (agence.getItemAt(i).getId() == compte.getIdAgence()) {
                    agence.setSelectedIndex(i);
                }
            }
            decouvert.setText(compte.getDecouvertAutorise().toPlainString());
            taux.setText(compte.getTauxInteret().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString());
        }
        adapterChampsAuType();

        contenu.add(OutilsVue.barre(OutilsVue.bouton("Enregistrer", e -> enregistrer()),
                OutilsVue.bouton("Annuler", e -> dispose())), BorderLayout.SOUTH);
        setContentPane(contenu);
        pack();
        setLocationRelativeTo(parent);
    }

    public boolean estEnregistre() {
        return enregistre;
    }

    /** Découvert seulement pour un compte courant ; taux seulement pour un compte épargne. */
    private void adapterChampsAuType() {
        boolean courant = type.getSelectedItem() == TypeCompte.COURANT;
        decouvert.setEnabled(courant);
        taux.setEnabled(!courant);
    }

    private void enregistrer() {
        TypeCompte typeChoisi = (TypeCompte) type.getSelectedItem();
        Agence agenceChoisie = (Agence) agence.getSelectedItem();
        if (agenceChoisie == null) {
            OutilsVue.erreur(this, "Veuillez choisir une agence.");
            return;
        }
        BigDecimal valeurDecouvert = BigDecimal.ZERO;
        BigDecimal valeurTaux = BigDecimal.ZERO;
        if (typeChoisi == TypeCompte.COURANT) {
            valeurDecouvert = ValidationUtil.lireMontant(decouvert.getText());
            if (valeurDecouvert == null) {
                OutilsVue.erreur(this, "Le découvert autorisé doit être un nombre (0 si aucun découvert).");
                return;
            }
        } else {
            BigDecimal pourcentage = ValidationUtil.lireMontant(taux.getText());
            if (pourcentage == null) {
                OutilsVue.erreur(this, "Le taux doit être un nombre, par exemple 3,5 pour 3,5 %.");
                return;
            }
            // Saisie en pourcentage (3,5) → stockage en décimal (0.035)
            valeurTaux = pourcentage.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP).stripTrailingZeros();
        }

        BigDecimal d = valeurDecouvert;
        BigDecimal t = valeurTaux;
        boolean ok;
        if (compte == null) {
            List<Integer> ids = titulaires.getSelectedValuesList().stream().map(Client::getId).toList();
            ok = OutilsVue.executer(this, () -> {
                Compte cree = compteService.ouvrirCompte(typeChoisi, agenceChoisie.getId(), d, t, ids);
                OutilsVue.info(this, "Compte " + cree.getNumero() + " ouvert avec succès.");
            });
        } else {
            ok = OutilsVue.executer(this, () -> compteService.modifierCompte(compte.getId(), agenceChoisie.getId(), d, t));
        }
        if (ok) {
            enregistre = true;
            dispose();
        }
    }
}
