package com.banque.vue;

import com.banque.modele.Client;
import com.banque.modele.Utilisateur;
import com.banque.service.ClientService;
import com.banque.util.FormatUtil;
import com.banque.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/** Onglet « Mes coordonnées » (client) : identité en lecture seule, contact modifiable. */
public class PanneauCoordonnees extends JPanel implements Rafraichissable {

    private final ClientService service = new ClientService();
    private final Utilisateur client;

    private final JLabel identite = new JLabel();
    private final JLabel cin = new JLabel();
    private final JLabel naissance = new JLabel();
    private final JTextField email = new JTextField(26);
    private final JTextField telephone = new JTextField(26);
    private final JTextField adresse = new JTextField(26);

    public PanneauCoordonnees(Utilisateur client) {
        super(new BorderLayout());
        this.client = client;

        JPanel formulaire = OutilsVue.formulaire(
                new String[]{"Nom et prénom :", "CIN :", "Date de naissance :", "Email :", "Téléphone (8 chiffres) :",
                        "Adresse :", ""},
                new JComponent[]{identite, cin, naissance, email, telephone, adresse,
                        OutilsVue.bouton("Enregistrer mes coordonnées", e -> enregistrer())});
        formulaire.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // FlowLayout garde le formulaire à sa largeur naturelle au lieu de l'étirer sur toute la fenêtre
        JPanel centre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        centre.add(formulaire);
        add(OutilsVue.titre("Mes coordonnées"), BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
        add(new JLabel("  Pour modifier votre nom, votre CIN ou votre date de naissance, adressez-vous à votre agence."),
                BorderLayout.SOUTH);
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            Client fiche = service.maFiche(client);
            identite.setText(fiche.getNomComplet());
            cin.setText(fiche.getCin());
            naissance.setText(FormatUtil.date(fiche.getDateNaissance()));
            email.setText(fiche.getEmail());
            telephone.setText(fiche.getTelephone());
            adresse.setText(fiche.getAdresse());
        });
    }

    private void enregistrer() {
        if (!ValidationUtil.emailValide(email.getText())) {
            OutilsVue.erreur(this, "L'adresse email n'est pas valide (exemple : nom@domaine.tn).");
            return;
        }
        if (!ValidationUtil.telephoneValide(telephone.getText())) {
            OutilsVue.erreur(this, "Le téléphone doit comporter exactement 8 chiffres.");
            return;
        }
        if (OutilsVue.executer(this, () -> service.modifierMesCoordonnees(client, email.getText(),
                telephone.getText(), adresse.getText()))) {
            OutilsVue.info(this, "Vos coordonnées ont été mises à jour.");
            rafraichir();
        }
    }
}
