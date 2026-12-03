package com.banque.vue;

import com.banque.modele.Client;
import com.banque.service.ClientService;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Onglet « Clients » (administrateur) : recherche et CRUD des clients. */
public class PanneauClients extends JPanel implements Rafraichissable {

    private final ClientService service = new ClientService();

    private final JTextField champRecherche = new JTextField(22);
    private final DefaultTableModel modele = OutilsVue.modele(
            new String[]{"CIN", "Nom", "Prénom", "Email", "Téléphone", "Adresse", "Date de naissance", "Client depuis"},
            new Class<?>[]{String.class, String.class, String.class, String.class, String.class, String.class,
                    LocalDate.class, LocalDateTime.class});
    private final JTable table = OutilsVue.table(modele);
    private final JLabel compteur = new JLabel();
    /** Les clients affichés, dans l'ordre des lignes du modèle. */
    private List<Client> clients = new ArrayList<>();

    public PanneauClients() {
        super(new BorderLayout());
        champRecherche.addActionListener(e -> rafraichir());   // Entrée = rechercher

        add(OutilsVue.barre(new JLabel("Rechercher (nom, prénom, CIN ou email) :"), champRecherche,
                OutilsVue.bouton("Rechercher", e -> rafraichir()),
                OutilsVue.bouton("Tout afficher", e -> {
                    champRecherche.setText("");
                    rafraichir();
                })), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(OutilsVue.barre(
                OutilsVue.bouton("Nouveau client", e -> ajouter()),
                OutilsVue.bouton("Modifier", e -> modifier()),
                OutilsVue.bouton("Supprimer", e -> supprimer()),
                compteur), BorderLayout.SOUTH);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    modifier();                                 // double-clic = modifier
                }
            }
        });
        rafraichir();
    }

    @Override
    public void rafraichir() {
        OutilsVue.executer(this, () -> {
            clients = service.rechercher(champRecherche.getText());
            modele.setRowCount(0);
            for (Client c : clients) {
                modele.addRow(new Object[]{c.getCin(), c.getNom(), c.getPrenom(), c.getEmail(), c.getTelephone(),
                        c.getAdresse(), c.getDateNaissance(), c.getDateCreation()});
            }
            compteur.setText("   " + clients.size() + " client(s)");
        });
    }

    private Client clientSelectionne() {
        int ligne = OutilsVue.ligneSelectionnee(table);
        if (ligne < 0) {
            OutilsVue.erreur(this, "Veuillez sélectionner un client dans la liste.");
            return null;
        }
        return clients.get(ligne);
    }

    private void ajouter() {
        DialogueClient dialogue = new DialogueClient(SwingUtilities.getWindowAncestor(this), null);
        dialogue.setVisible(true);
        if (dialogue.estEnregistre()) {
            rafraichir();
        }
    }

    private void modifier() {
        Client client = clientSelectionne();
        if (client != null) {
            DialogueClient dialogue = new DialogueClient(SwingUtilities.getWindowAncestor(this), client);
            dialogue.setVisible(true);
            if (dialogue.estEnregistre()) {
                rafraichir();
            }
        }
    }

    private void supprimer() {
        Client client = clientSelectionne();
        if (client != null && OutilsVue.confirmer(this, "Supprimer définitivement le client "
                + client.getNomComplet() + " ?\nSon accès à l'espace client sera également supprimé.")) {
            if (OutilsVue.executer(this, () -> service.supprimer(client.getId()))) {
                rafraichir();
            }
        }
    }
}
