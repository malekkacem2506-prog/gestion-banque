package com.banque.vue;

import com.banque.modele.Utilisateur;
import com.banque.service.UtilisateurService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * Structure commune aux deux espaces (administrateur et client) :
 * un bandeau en haut (utilisateur connecté, mot de passe, déconnexion) et des onglets.
 */
abstract class FenetreBase extends JFrame {

    protected final Utilisateur utilisateur;
    protected final JTabbedPane onglets = new JTabbedPane();

    FenetreBase(String titreEspace, Utilisateur utilisateur) {
        super("Gestion d'une Banque — " + titreEspace);
        this.utilisateur = utilisateur;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(bandeau(titreEspace), BorderLayout.NORTH);
        add(onglets, BorderLayout.CENTER);

        // Chaque fois qu'on change d'onglet, ses données sont rechargées depuis la base
        onglets.addChangeListener(e -> {
            Component panneau = onglets.getSelectedComponent();
            if (panneau instanceof Rafraichissable r) {
                r.rafraichir();
            }
        });
        setSize(1180, 700);
        setMinimumSize(new Dimension(950, 560));
        setLocationRelativeTo(null);
    }

    protected void ajouterOnglet(String titre, JComponent panneau) {
        onglets.addTab(titre, panneau);
    }

    private JPanel bandeau(String titreEspace) {
        JLabel titre = new JLabel("Banque — " + titreEspace);
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 18f));
        titre.setForeground(Color.WHITE);

        JLabel connecte = new JLabel("Connecté : " + utilisateur.getLogin() + "  ");
        connecte.setForeground(Color.WHITE);
        JButton motDePasse = OutilsVue.bouton("Changer mon mot de passe", e -> changerMotDePasse());
        JButton deconnexion = OutilsVue.bouton("Déconnexion", e -> deconnecter());

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        droite.setOpaque(false);
        droite.add(connecte);
        droite.add(motDePasse);
        droite.add(deconnexion);

        JPanel bandeau = new JPanel(new BorderLayout());
        bandeau.setBackground(OutilsVue.COULEUR_PRINCIPALE);
        bandeau.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 8));
        bandeau.add(titre, BorderLayout.WEST);
        bandeau.add(droite, BorderLayout.EAST);
        return bandeau;
    }

    private void deconnecter() {
        if (OutilsVue.confirmer(this, "Voulez-vous vous déconnecter ?")) {
            dispose();
            new FenetreConnexion().setVisible(true);
        }
    }

    private void changerMotDePasse() {
        JPasswordField ancien = new JPasswordField(16);
        JPasswordField nouveau = new JPasswordField(16);
        JPasswordField confirmation = new JPasswordField(16);
        JPanel formulaire = OutilsVue.formulaire(
                new String[]{"Mot de passe actuel :", "Nouveau mot de passe :", "Confirmation :"},
                new JComponent[]{ancien, nouveau, confirmation});

        int choix = JOptionPane.showConfirmDialog(this, formulaire, "Changer mon mot de passe",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix == JOptionPane.OK_OPTION) {
            boolean ok = OutilsVue.executer(this, () -> new UtilisateurService().changerMonMotDePasse(utilisateur,
                    new String(ancien.getPassword()), new String(nouveau.getPassword()),
                    new String(confirmation.getPassword())));
            if (ok) {
                OutilsVue.info(this, "Votre mot de passe a été modifié.");
            }
        }
    }
}
