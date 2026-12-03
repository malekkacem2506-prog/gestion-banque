package com.banque.vue;

import com.banque.modele.Utilisateur;
import com.banque.service.UtilisateurService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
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

        // Navigation latérale, comme la barre de menu de la version web
        onglets.setTabPlacement(JTabbedPane.LEFT);
        onglets.putClientProperty("JTabbedPane.tabAlignment", SwingConstants.LEADING);
        onglets.putClientProperty("JTabbedPane.minimumTabWidth", 190);
        onglets.putClientProperty("JTabbedPane.tabInsets", new java.awt.Insets(0, 18, 0, 18));
        onglets.putClientProperty("JTabbedPane.tabAreaInsets", new java.awt.Insets(14, 0, 0, 0));

        // Chaque fois qu'on change d'onglet, ses données sont rechargées depuis la base
        onglets.addChangeListener(e -> {
            Component panneau = onglets.getSelectedComponent();
            if (panneau instanceof Rafraichissable r) {
                r.rafraichir();
            }
        });
        setSize(1280, 760);
        setMinimumSize(new Dimension(950, 560));
        setLocationRelativeTo(null);
    }

    protected void ajouterOnglet(String titre, JComponent panneau) {
        onglets.addTab(titre, panneau);
    }

    private JPanel bandeau(String titreEspace) {
        JLabel logo = new JLabel("<html><span style='font-size:18px;color:#a5b4fc'>\u25C6</span></html>");
        JLabel titre = new JLabel("<html><b style='font-size:13px'>Banque</b><br>"
                + "<span style='color:#94a3b8'>" + titreEspace + "</span></html>");
        titre.setForeground(Color.WHITE);
        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        gauche.setOpaque(false);
        gauche.add(logo);
        gauche.add(titre);

        JLabel connecte = new JLabel("<html><b>" + utilisateur.getLogin() + "</b> <span style='color:#94a3b8'>· "
                + utilisateur.getRole() + "</span></html>");
        connecte.setForeground(Color.WHITE);
        JButton motDePasse = OutilsVue.bouton("Mot de passe", e -> changerMotDePasse());
        JButton deconnexion = OutilsVue.boutonPrincipal("Déconnexion", e -> deconnecter());

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);
        droite.add(connecte);
        droite.add(Box.createHorizontalStrut(8));
        droite.add(motDePasse);
        droite.add(deconnexion);

        JPanel bandeau = new JPanel(new BorderLayout());
        bandeau.setBackground(OutilsVue.COULEUR_SOMBRE);
        bandeau.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        bandeau.add(gauche, BorderLayout.WEST);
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
