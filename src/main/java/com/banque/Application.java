package com.banque;

import com.banque.util.ConnexionBD;
import com.banque.vue.FenetreConnexion;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.sql.SQLException;

/**
 * Point d'entrée de l'application « Gestion d'une Banque ».
 * <ul>
 *   <li>sans argument : version bureau (Swing) ;</li>
 *   <li>avec {@code --web} : version web, à ouvrir dans un navigateur (http://localhost:8080).</li>
 * </ul>
 * Les deux versions partagent les mêmes couches service, DAO et modèle.
 */
public final class Application {

    private Application() {
    }

    public static void main(String[] args) throws java.io.IOException {
        if (args.length > 0 && args[0].equals("--web")) {
            com.banque.web.ServeurWeb.demarrer();
            return;
        }
        // Toute l'interface Swing doit être manipulée depuis le thread graphique (EDT)
        SwingUtilities.invokeLater(Application::demarrer);
    }

    private static void demarrer() {
        appliquerTheme();
        try {
            ConnexionBD.getInstance().getConnexion();
        } catch (SQLException | IllegalStateException e) {
            JOptionPane.showMessageDialog(null,
                    "Impossible de se connecter à la base de données.\n\n" + e.getMessage()
                            + "\n\nVérifiez que MySQL est démarré et que le fichier db.properties est correct.",
                    "Gestion d'une Banque", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        // Fermeture propre de la connexion quand l'application se termine
        Runtime.getRuntime().addShutdownHook(new Thread(() -> ConnexionBD.getInstance().fermer()));
        new FenetreConnexion().setVisible(true);
    }

    /** Thème « Nimbus », inclus dans le JDK : même apparence sous Windows, Linux et macOS. */
    private static void appliquerTheme() {
        try {
            for (UIManager.LookAndFeelInfo theme : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(theme.getName())) {
                    UIManager.setLookAndFeel(theme.getClassName());
                    return;
                }
            }
        } catch (Exception e) {
            // Thème par défaut si Nimbus n'est pas disponible : sans conséquence
        }
    }
}
