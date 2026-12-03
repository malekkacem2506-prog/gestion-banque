package com.banque.vue;

import com.banque.modele.Client;
import com.banque.service.ClientService;
import com.banque.util.FormatUtil;
import com.banque.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Window;
import java.time.LocalDate;

/** Formulaire d'ajout ou de modification d'un client (avec création optionnelle de son accès). */
public class DialogueClient extends JDialog {

    private final ClientService service = new ClientService();
    private final Client client;          // null = création
    private boolean enregistre = false;

    private final JTextField cin = new JTextField(20);
    private final JTextField nom = new JTextField(20);
    private final JTextField prenom = new JTextField(20);
    private final JTextField email = new JTextField(20);
    private final JTextField telephone = new JTextField(20);
    private final JTextField adresse = new JTextField(20);
    private final JTextField dateNaissance = new JTextField(20);
    private final JCheckBox creerAcces = new JCheckBox("Créer un accès à l'espace client");
    private final JTextField login = new JTextField(20);
    private final JPasswordField motDePasse = new JPasswordField(20);

    public DialogueClient(Window parent, Client client) {
        super(parent, client == null ? "Nouveau client" : "Modifier le client", ModalityType.APPLICATION_MODAL);
        this.client = client;

        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contenu.add(OutilsVue.formulaire(
                new String[]{"CIN (8 chiffres) :", "Nom :", "Prénom :", "Email :", "Téléphone (8 chiffres) :",
                        "Adresse :", "Date de naissance (jj/mm/aaaa) :"},
                new JComponent[]{cin, nom, prenom, email, telephone, adresse, dateNaissance}), BorderLayout.NORTH);

        if (client == null) {
            // Création : on peut directement créer le login du client
            login.setEnabled(false);
            motDePasse.setEnabled(false);
            creerAcces.addActionListener(e -> {
                login.setEnabled(creerAcces.isSelected());
                motDePasse.setEnabled(creerAcces.isSelected());
            });
            JPanel acces = OutilsVue.formulaire(new String[]{"", "Login :", "Mot de passe (6 car. min.) :"},
                    new JComponent[]{creerAcces, login, motDePasse});
            acces.setBorder(BorderFactory.createTitledBorder("Accès à l'application"));
            contenu.add(acces, BorderLayout.CENTER);
        } else {
            remplir(client);
        }

        contenu.add(OutilsVue.barre(OutilsVue.bouton("Enregistrer", e -> enregistrer()),
                OutilsVue.bouton("Annuler", e -> dispose())), BorderLayout.SOUTH);
        setContentPane(contenu);
        pack();
        setLocationRelativeTo(parent);
    }

    public boolean estEnregistre() {
        return enregistre;
    }

    private void remplir(Client c) {
        cin.setText(c.getCin());
        nom.setText(c.getNom());
        prenom.setText(c.getPrenom());
        email.setText(c.getEmail());
        telephone.setText(c.getTelephone());
        adresse.setText(c.getAdresse());
        dateNaissance.setText(FormatUtil.date(c.getDateNaissance()));
    }

    /** Contrôles de saisie immédiats (le service refait les mêmes contrôles). */
    private String verifierSaisie() {
        if (ValidationUtil.estVide(cin.getText()) || ValidationUtil.estVide(nom.getText())
                || ValidationUtil.estVide(prenom.getText()) || ValidationUtil.estVide(email.getText())
                || ValidationUtil.estVide(telephone.getText()) || ValidationUtil.estVide(dateNaissance.getText())) {
            return "Tous les champs sont obligatoires, sauf l'adresse.";
        }
        if (!ValidationUtil.cinValide(cin.getText())) {
            return "La CIN doit comporter exactement 8 chiffres.";
        }
        if (!ValidationUtil.emailValide(email.getText())) {
            return "L'adresse email n'est pas valide (exemple : nom@domaine.tn).";
        }
        if (!ValidationUtil.telephoneValide(telephone.getText())) {
            return "Le téléphone doit comporter exactement 8 chiffres.";
        }
        if (ValidationUtil.lireDate(dateNaissance.getText()) == null) {
            return "La date de naissance doit être au format jj/mm/aaaa (exemple : 25/06/1990).";
        }
        if (creerAcces.isSelected() && ValidationUtil.estVide(login.getText())) {
            return "Veuillez saisir le login du client.";
        }
        return null;
    }

    private void enregistrer() {
        String probleme = verifierSaisie();
        if (probleme != null) {
            OutilsVue.erreur(this, probleme);
            return;
        }
        Client c = client != null ? client : new Client();
        c.setCin(cin.getText());
        c.setNom(nom.getText());
        c.setPrenom(prenom.getText());
        c.setEmail(email.getText());
        c.setTelephone(telephone.getText());
        c.setAdresse(adresse.getText());
        LocalDate naissance = ValidationUtil.lireDate(dateNaissance.getText());
        c.setDateNaissance(naissance);

        boolean ok;
        if (client == null) {
            String loginSaisi = creerAcces.isSelected() ? login.getText() : null;
            String mdp = new String(motDePasse.getPassword());
            ok = OutilsVue.executer(this, () -> service.ajouter(c, loginSaisi, mdp));
        } else {
            ok = OutilsVue.executer(this, () -> service.modifier(c));
        }
        if (ok) {
            enregistre = true;
            dispose();
        }
    }
}
