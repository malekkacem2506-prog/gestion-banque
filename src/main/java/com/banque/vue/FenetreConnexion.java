package com.banque.vue;

import com.banque.modele.Utilisateur;
import com.banque.service.AuthentificationService;
import com.banque.service.ErreurTechniqueException;
import com.banque.service.RegleMetierException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Font;

/**
 * Fenêtre de connexion. Selon le rôle retourné par le service, ouvre
 * l'espace administrateur ou l'espace client.
 */
public class FenetreConnexion extends JFrame {

    private final AuthentificationService authentification = new AuthentificationService();

    private final JTextField champLogin = new JTextField(18);
    private final JPasswordField champMotDePasse = new JPasswordField(18);
    private final JLabel message = new JLabel(" ", SwingConstants.CENTER);

    public FenetreConnexion() {
        super("Gestion d'une Banque — Connexion");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // ----- Partie gauche : panneau décoratif en dégradé (comme la page web de connexion)
        JPanel visuel = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x312E81), getWidth(), getHeight(), new Color(0x7C3AED)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fillOval(getWidth() - 160, -80, 260, 260);
                g2.fillOval(-90, getHeight() - 140, 220, 220);
                g2.dispose();
            }
        };
        visuel.setPreferredSize(new Dimension(360, 440));
        JLabel accroche = new JLabel("<html><div style='width:240px'>"
                + "<div style='font-size:22px;color:#a5b4fc'>\u25C6 Banque</div><br>"
                + "<div style='font-size:20px;font-weight:bold'>Vos comptes, simplement et en toute sécurité.</div><br>"
                + "<div style='color:#e0e7ff'>\u2713 Mots de passe protégés par BCrypt<br>"
                + "\u2713 Virements instantanés<br>\u2713 Historique filtrable et triable</div></div></html>");
        accroche.setForeground(Color.WHITE);
        visuel.add(accroche);

        // ----- Partie droite : le formulaire
        JLabel titre = new JLabel("Connexion");
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 24f));
        JLabel sousTitre = new JLabel("Accédez à votre espace sécurisé.");
        sousTitre.setForeground(new Color(0x6B7280));
        champLogin.putClientProperty("JTextField.placeholderText", "ex. amine");
        champMotDePasse.putClientProperty("JTextField.placeholderText", "Mot de passe");
        champMotDePasse.putClientProperty("JPasswordField.showRevealButton", true);
        message.setForeground(OutilsVue.COULEUR_NEGATIF);
        message.setHorizontalAlignment(SwingConstants.LEFT);

        JButton boutonConnexion = OutilsVue.boutonPrincipal("Se connecter", e -> seConnecter());
        getRootPane().setDefaultButton(boutonConnexion);     // la touche Entrée valide le formulaire

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBackground(Color.WHITE);
        formulaire.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.anchor = GridBagConstraints.LINE_START;
        Component[] lignes = {titre, sousTitre, etiquette("Identifiant"), champLogin,
                etiquette("Mot de passe"), champMotDePasse, message, boutonConnexion};
        int[] espacesAvant = {0, 4, 22, 6, 14, 6, 8, 6};
        for (int i = 0; i < lignes.length; i++) {
            c.gridy = i;
            c.insets = new Insets(espacesAvant[i], 0, 0, 0);
            formulaire.add(lignes[i], c);
        }
        champLogin.setPreferredSize(new Dimension(280, 38));
        champMotDePasse.setPreferredSize(new Dimension(280, 38));
        boutonConnexion.setPreferredSize(new Dimension(280, 40));

        setLayout(new BorderLayout());
        add(visuel, BorderLayout.WEST);
        add(formulaire, BorderLayout.CENTER);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private static JLabel etiquette(String texte) {
        JLabel label = new JLabel(texte);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    private void seConnecter() {
        String login = champLogin.getText();
        String motDePasse = new String(champMotDePasse.getPassword());
        try {
            Utilisateur utilisateur = authentification.connecter(login, motDePasse);
            dispose();
            if (utilisateur.estAdmin()) {
                new FenetreAdmin(utilisateur).setVisible(true);
            } else {
                new FenetreClient(utilisateur).setVisible(true);
            }
        } catch (RegleMetierException e) {
            // Même message pour login inconnu, mauvais mot de passe ou tentative d'injection SQL
            message.setText(e.getMessage());
            champMotDePasse.setText("");
            champMotDePasse.requestFocusInWindow();
        } catch (ErreurTechniqueException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur technique", JOptionPane.ERROR_MESSAGE);
        }
    }
}
