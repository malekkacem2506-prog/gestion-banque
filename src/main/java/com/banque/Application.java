package com.banque;

import com.banque.util.ConnexionBD;
import com.banque.vue.FenetreConnexion;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import javax.swing.plaf.FontUIResource;
import java.awt.Insets;
import java.util.Map;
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

    /**
     * Thème moderne <b>FlatLaf</b> (même palette que la version web) : coins arrondis,
     * couleur d'accent indigo, tableaux aérés. Si FlatLaf n'était pas disponible, on se
     * rabat sur Nimbus, inclus dans le JDK.
     */
    private static void appliquerTheme() {
        try {
            FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#4f46e5"));
            FlatLightLaf.setup();
            // FlatLaf reprend la police du système, parfois en gras (ex. « Ubuntu Sans Bold ») :
            // on garde la même famille, mais en style normal, pour que les titres ressortent.
            Font police = UIManager.getFont("defaultFont");
            UIManager.put("defaultFont", new FontUIResource(police.getFamily(), Font.PLAIN, Math.max(13, police.getSize() - 1)));
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Component.focusWidth", 2);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
            UIManager.put("Table.rowHeight", 32);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.gridColor", new Color(0xF1F2F4));
            UIManager.put("Table.selectionBackground", new Color(0xEEF2FF));
            UIManager.put("Table.selectionForeground", new Color(0x111827));
            UIManager.put("TableHeader.height", 36);
            UIManager.put("TableHeader.background", new Color(0xF9FAFB));
            UIManager.put("TableHeader.foreground", new Color(0x6B7280));
            UIManager.put("TabbedPane.tabHeight", 44);
            UIManager.put("TabbedPane.selectedBackground", new Color(0xEEF2FF));
            UIManager.put("TabbedPane.underlineColor", new Color(0x4F46E5));
            UIManager.put("TabbedPane.tabSelectionHeight", 3);
            UIManager.put("Panel.background", new Color(0xF5F7FB));
            UIManager.put("TitlePane.unifiedBackground", true);
        } catch (RuntimeException | LinkageError e) {
            try {
                for (UIManager.LookAndFeelInfo theme : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(theme.getName())) {
                        UIManager.setLookAndFeel(theme.getClassName());
                    }
                }
            } catch (Exception ignore) {
                // thème par défaut : sans conséquence
            }
        }
    }
}
