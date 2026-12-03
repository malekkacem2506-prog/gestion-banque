package com.banque.vue;

import com.banque.service.ErreurTechniqueException;
import com.banque.service.RegleMetierException;
import com.banque.util.FormatUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Petits outils partagés par toutes les fenêtres : tableaux triables, formulaires,
 * boîtes de dialogue et traitement uniforme des erreurs.
 */
public final class OutilsVue {

    /** Mêmes couleurs que la version web. */
    public static final Color COULEUR_PRINCIPALE = new Color(0x4F46E5);
    public static final Color COULEUR_SOMBRE = new Color(0x0F172A);
    public static final Color COULEUR_NEGATIF = new Color(0xDC2626);
    /** Texte proposé dans les listes déroulantes de filtres pour « pas de filtre ». */
    public static final String TOUS = "Tous";

    private OutilsVue() {
    }

    // =====================================================================
    //  Exécution d'une action et affichage des erreurs
    // =====================================================================

    /** Une action qui appelle la couche service et peut être refusée par une règle métier. */
    @FunctionalInterface
    public interface ActionMetier {
        void executer() throws RegleMetierException;
    }

    /**
     * Exécute l'action ; si elle est refusée, affiche le message en français.
     * C'est le SEUL endroit où la vue traite les exceptions des services.
     *
     * @return true si l'action a réussi
     */
    public static boolean executer(Component parent, ActionMetier action) {
        try {
            action.executer();
            return true;
        } catch (RegleMetierException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Opération refusée", JOptionPane.WARNING_MESSAGE);
        } catch (ErreurTechniqueException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Erreur technique", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    public static void erreur(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Saisie incorrecte", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Demande une confirmation Oui/Non (utilisée avant toute suppression). */
    public static boolean confirmer(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Confirmation", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // =====================================================================
    //  Tableaux (JTable triables)
    // =====================================================================

    /**
     * Modèle de tableau non modifiable dont chaque colonne déclare son type.
     * Connaître le type permet au tri de comparer des nombres et des dates (et non du texte :
     * sinon « 900 » serait classé après « 1000 »).
     */
    public static DefaultTableModel modele(String[] colonnes, Class<?>[] types) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public Class<?> getColumnClass(int colonne) {
                return types[colonne];
            }

            @Override
            public boolean isCellEditable(int ligne, int colonne) {
                return false;
            }
        };
    }

    /** Tableau triable par clic sur l'en-tête, avec affichage français des montants et dates. */
    public static JTable table(DefaultTableModel modele) {
        JTable table = new JTable(modele);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(BigDecimal.class, new RenduMontant());
        table.setDefaultRenderer(com.banque.modele.StatutCompte.class, new RenduStatut());
        table.setDefaultRenderer(LocalDate.class, new RenduTexte(v -> FormatUtil.date((LocalDate) v)));
        table.setDefaultRenderer(LocalDateTime.class, new RenduTexte(v -> FormatUtil.dateHeure((LocalDateTime) v)));
        return table;
    }

    /**
     * Index (dans le modèle) de la ligne sélectionnée, ou -1.
     * Indispensable avec le tri : la 1re ligne AFFICHÉE n'est pas forcément la 1re ligne du MODÈLE.
     */
    public static int ligneSelectionnee(JTable table) {
        int ligneVue = table.getSelectedRow();
        return ligneVue < 0 ? -1 : table.convertRowIndexToModel(ligneVue);
    }

    /** Montants alignés à droite, 3 décimales, négatifs en rouge. */
    private static class RenduMontant extends DefaultTableCellRenderer {
        RenduMontant() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object valeur, boolean selection,
                                                       boolean focus, int ligne, int colonne) {
            super.getTableCellRendererComponent(table, valeur, selection, focus, ligne, colonne);
            BigDecimal montant = (BigDecimal) valeur;
            setText(FormatUtil.nombre(montant));
            if (!selection) {
                setForeground(montant != null && montant.signum() < 0 ? COULEUR_NEGATIF : table.getForeground());
            }
            return this;
        }
    }

    /** Statut d'un compte en couleur : vert (actif), orange (bloqué), gris (fermé), comme sur le web. */
    private static class RenduStatut extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object valeur, boolean selection,
                                                       boolean focus, int ligne, int colonne) {
            super.getTableCellRendererComponent(table, valeur, selection, focus, ligne, colonne);
            setText(valeur == null ? "" : "\u25CF " + valeur);
            if (valeur instanceof com.banque.modele.StatutCompte statut) {
                setForeground(switch (statut) {
                    case ACTIF -> new Color(0x059669);
                    case BLOQUE -> new Color(0xD97706);
                    case FERME -> new Color(0x6B7280);
                });
            }
            return this;
        }
    }

    /** Affiche une valeur grâce à une fonction de mise en forme (dates). */
    private static class RenduTexte extends DefaultTableCellRenderer {
        private final java.util.function.Function<Object, String> format;

        RenduTexte(java.util.function.Function<Object, String> format) {
            this.format = format;
        }

        @Override
        protected void setValue(Object valeur) {
            setText(valeur == null ? "" : format.apply(valeur));
        }
    }

    // =====================================================================
    //  Mise en page
    // =====================================================================

    /** Formulaire à deux colonnes : libellés à gauche, champs à droite. */
    public static JPanel formulaire(String[] libelles, JComponent[] champs) {
        JPanel panneau = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        for (int i = 0; i < libelles.length; i++) {
            c.gridy = i;
            c.gridx = 0;
            c.weightx = 0;
            c.anchor = GridBagConstraints.LINE_END;
            c.fill = GridBagConstraints.NONE;
            panneau.add(new JLabel(libelles[i]), c);
            c.gridx = 1;
            c.weightx = 1;
            c.anchor = GridBagConstraints.LINE_START;
            c.fill = GridBagConstraints.HORIZONTAL;
            panneau.add(champs[i], c);
        }
        return panneau;
    }

    /** Rangée de composants alignés à gauche (barres de filtres et de boutons). */
    public static JPanel barre(JComponent... composants) {
        JPanel panneau = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (JComponent composant : composants) {
            panneau.add(composant);
        }
        return panneau;
    }

    public static JButton bouton(String texte, ActionListener action) {
        JButton bouton = new JButton(texte);
        bouton.addActionListener(action);
        return bouton;
    }

    /** Bouton d'action principale (fond indigo). */
    public static JButton boutonPrincipal(String texte, ActionListener action) {
        JButton bouton = bouton(texte, action);
        bouton.setBackground(COULEUR_PRINCIPALE);
        bouton.setForeground(Color.WHITE);
        bouton.setFont(bouton.getFont().deriveFont(Font.BOLD));
        return bouton;
    }

    public static JLabel titre(String texte) {
        JLabel label = new JLabel(texte);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 18f));
        label.setForeground(new Color(0x111827));
        label.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));
        return label;
    }

    /** Liste déroulante de filtre : « Tous » suivi des valeurs proposées. */
    @SafeVarargs
    public static <T> JComboBox<Object> comboFiltre(T... valeurs) {
        JComboBox<Object> combo = new JComboBox<>();
        combo.addItem(TOUS);
        for (T valeur : valeurs) {
            combo.addItem(valeur);
        }
        return combo;
    }

    /** Valeur choisie dans un combo de filtre, ou null si « Tous » est sélectionné. */
    @SuppressWarnings("unchecked")
    public static <T> T valeurFiltre(JComboBox<Object> combo) {
        Object valeur = combo.getSelectedItem();
        return TOUS.equals(valeur) ? null : (T) valeur;
    }
}
