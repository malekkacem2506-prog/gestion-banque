package com.banque.vue;

import com.banque.modele.Client;
import com.banque.modele.Role;
import com.banque.modele.Utilisateur;
import com.banque.service.ClientService;
import com.banque.service.UtilisateurService;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Onglet « Utilisateurs » (administrateur) : comptes de connexion.
 * La colonne « Hash » montre que seuls des hashs BCrypt sont stockés, jamais les mots de passe.
 */
public class PanneauUtilisateurs extends JPanel implements Rafraichissable {

    private static final String AUCUN_CLIENT = "(aucun)";

    private final UtilisateurService service = new UtilisateurService();
    private final ClientService clientService = new ClientService();
    private final Utilisateur administrateur;

    private final DefaultTableModel modele = OutilsVue.modele(
            new String[]{"Login", "Rôle", "Client associé", "Hash du mot de passe (BCrypt)"},
            new Class<?>[]{String.class, Role.class, String.class, String.class});
    private final JTable table = OutilsVue.table(modele);
    private List<Utilisateur> utilisateurs = new ArrayList<>();
    private Map<Integer, Client> clientsParId = new HashMap<>();

    public PanneauUtilisateurs(Utilisateur administrateur) {
        super(new BorderLayout());
        this.administrateur = administrateur;
        table.getColumnModel().getColumn(3).setPreferredWidth(430);

        add(OutilsVue.titre("Comptes de connexion"), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel bas = new JPanel(new BorderLayout());
        bas.add(OutilsVue.barre(
                OutilsVue.bouton("Nouvel utilisateur", e -> creer()),
                OutilsVue.bouton("Modifier", e -> modifier()),
                OutilsVue.bouton("Réinitialiser le mot de passe", e -> reinitialiser()),
                OutilsVue.bouton("Supprimer", e -> supprimer())), BorderLayout.NORTH);
        bas.add(new JLabel("  Les mots de passe ne sont jamais enregistrés : seule leur empreinte BCrypt "
                + "(avec un sel aléatoire) est stockée."), BorderLayout.SOUTH);
        add(bas, BorderLayout.SOUTH);
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            clientsParId = new HashMap<>();
            for (Client c : clientService.lister()) {
                clientsParId.put(c.getId(), c);
            }
            utilisateurs = service.lister();
            modele.setRowCount(0);
            for (Utilisateur u : utilisateurs) {
                Client c = u.getIdClient() == null ? null : clientsParId.get(u.getIdClient());
                modele.addRow(new Object[]{u.getLogin(), u.getRole(), c == null ? "" : c.getNomComplet(),
                        u.getMotDePasseHash()});
            }
        });
    }

    private Utilisateur selection() {
        int ligne = OutilsVue.ligneSelectionnee(table);
        if (ligne < 0) {
            OutilsVue.erreur(this, "Veuillez sélectionner un utilisateur.");
            return null;
        }
        return utilisateurs.get(ligne);
    }

    /** Liste déroulante des clients, précédée de « (aucun) » pour un administrateur. */
    private JComboBox<Object> comboClients(Integer idSelectionne) {
        JComboBox<Object> combo = new JComboBox<>();
        combo.addItem(AUCUN_CLIENT);
        clientsParId.values().stream()
                .sorted((a, b) -> a.getNomComplet().compareToIgnoreCase(b.getNomComplet()))
                .forEach(combo::addItem);
        if (idSelectionne != null) {
            combo.setSelectedItem(clientsParId.get(idSelectionne));
        }
        return combo;
    }

    private static Integer idClient(JComboBox<Object> combo) {
        return combo.getSelectedItem() instanceof Client c ? c.getId() : null;
    }

    private boolean afficher(JPanel formulaire, String titre) {
        return JOptionPane.showConfirmDialog(this, formulaire, titre, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void creer() {
        JTextField login = new JTextField(16);
        JPasswordField motDePasse = new JPasswordField(16);
        JComboBox<Role> role = new JComboBox<>(Role.values());
        role.setSelectedItem(Role.CLIENT);
        JComboBox<Object> client = comboClients(null);
        JPanel formulaire = OutilsVue.formulaire(
                new String[]{"Login :", "Mot de passe (6 car. min.) :", "Rôle :", "Client associé :"},
                new JComponent[]{login, motDePasse, role, client});

        boolean termine = false;
        while (!termine && afficher(formulaire, "Nouvel utilisateur")) {
            termine = OutilsVue.executer(this, () -> service.creer(login.getText(),
                    new String(motDePasse.getPassword()), (Role) role.getSelectedItem(), idClient(client)));
        }
        rafraichir();
    }

    private void modifier() {
        Utilisateur u = selection();
        if (u == null) {
            return;
        }
        JTextField login = new JTextField(u.getLogin(), 16);
        JComboBox<Role> role = new JComboBox<>(Role.values());
        role.setSelectedItem(u.getRole());
        JComboBox<Object> client = comboClients(u.getIdClient());
        JPanel formulaire = OutilsVue.formulaire(new String[]{"Login :", "Rôle :", "Client associé :"},
                new JComponent[]{login, role, client});

        boolean termine = false;
        while (!termine && afficher(formulaire, "Modifier l'utilisateur " + u.getLogin())) {
            Utilisateur modifie = new Utilisateur(login.getText().trim(), u.getMotDePasseHash(),
                    (Role) role.getSelectedItem(), idClient(client));
            modifie.setId(u.getId());
            termine = OutilsVue.executer(this, () -> service.modifier(administrateur, modifie));
        }
        rafraichir();
    }

    private void reinitialiser() {
        Utilisateur u = selection();
        if (u == null) {
            return;
        }
        JPasswordField motDePasse = new JPasswordField(16);
        JPanel formulaire = OutilsVue.formulaire(new String[]{"Nouveau mot de passe :"}, new JComponent[]{motDePasse});
        if (afficher(formulaire, "Réinitialiser le mot de passe de " + u.getLogin())
                && OutilsVue.executer(this, () -> service.reinitialiserMotDePasse(u.getId(),
                new String(motDePasse.getPassword())))) {
            OutilsVue.info(this, "Mot de passe de " + u.getLogin() + " réinitialisé.");
            rafraichir();
        }
    }

    private void supprimer() {
        Utilisateur u = selection();
        if (u != null && OutilsVue.confirmer(this, "Supprimer l'utilisateur " + u.getLogin()
                + " ?\nIl ne pourra plus se connecter (la fiche client éventuelle est conservée).")
                && OutilsVue.executer(this, () -> service.supprimer(administrateur, u.getId()))) {
            rafraichir();
        }
    }
}
