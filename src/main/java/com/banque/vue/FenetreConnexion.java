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

        JLabel titre = new JLabel("Banque — Espace sécurisé", SwingConstants.CENTER);
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 20f));
        titre.setForeground(OutilsVue.COULEUR_PRINCIPALE);
        titre.setBorder(BorderFactory.createEmptyBorder(18, 10, 8, 10));

        JPanel formulaire = OutilsVue.formulaire(new String[]{"Login :", "Mot de passe :"},
                new JComponent[]{champLogin, champMotDePasse});
        formulaire.setBorder(BorderFactory.createEmptyBorder(6, 24, 6, 24));

        JButton boutonConnexion = OutilsVue.bouton("Se connecter", e -> seConnecter());
        getRootPane().setDefaultButton(boutonConnexion);     // la touche Entrée valide le formulaire

        message.setForeground(OutilsVue.COULEUR_NEGATIF);
        JPanel bas = new JPanel(new BorderLayout());
        bas.add(message, BorderLayout.NORTH);
        JPanel zoneBouton = new JPanel();
        zoneBouton.add(boutonConnexion);
        bas.add(zoneBouton, BorderLayout.CENTER);
        bas.setBorder(BorderFactory.createEmptyBorder(0, 10, 14, 10));

        setLayout(new BorderLayout());
        add(titre, BorderLayout.NORTH);
        add(formulaire, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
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
