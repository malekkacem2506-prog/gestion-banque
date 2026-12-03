package com.banque.vue;

import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.service.ClientService;
import com.banque.service.CompteService;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;

/** Gestion des titulaires d'un compte (relation N:M) : ajout ou retrait d'un co-titulaire. */
public class DialogueTitulaires extends JDialog {

    private final CompteService service = new CompteService();
    private final Compte compte;
    private final JList<Client> liste = new JList<>();
    private final JComboBox<Client> clients = new JComboBox<>();

    public DialogueTitulaires(Window parent, Compte compte) {
        super(parent, "Titulaires du compte " + compte.getNumero(), ModalityType.APPLICATION_MODAL);
        this.compte = compte;

        OutilsVue.executer(this, () -> {
            for (Client c : new ClientService().lister()) {
                clients.addItem(c);
            }
        });

        JScrollPane defilement = new JScrollPane(liste);
        defilement.setPreferredSize(new Dimension(420, 140));

        JPanel contenu = new JPanel(new BorderLayout(0, 8));
        contenu.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contenu.add(new JLabel("Plusieurs titulaires = compte joint. Un compte garde toujours au moins un titulaire."),
                BorderLayout.NORTH);
        contenu.add(defilement, BorderLayout.CENTER);

        JPanel bas = new JPanel(new BorderLayout());
        bas.add(OutilsVue.barre(new JLabel("Client :"), clients,
                OutilsVue.bouton("Ajouter comme titulaire", e -> ajouter())), BorderLayout.NORTH);
        bas.add(OutilsVue.barre(OutilsVue.bouton("Retirer le titulaire sélectionné", e -> retirer()),
                OutilsVue.bouton("Fermer", e -> dispose())), BorderLayout.SOUTH);
        contenu.add(bas, BorderLayout.SOUTH);

        setContentPane(contenu);
        rafraichir();
        pack();
        setLocationRelativeTo(parent);
    }

    private void rafraichir() {
        OutilsVue.executer(this, () -> liste.setListData(service.titulaires(compte.getId()).toArray(new Client[0])));
    }

    private void ajouter() {
        Client client = (Client) clients.getSelectedItem();
        if (client != null && OutilsVue.executer(this, () -> service.ajouterTitulaire(compte.getId(), client.getId()))) {
            rafraichir();
        }
    }

    private void retirer() {
        Client client = liste.getSelectedValue();
        if (client == null) {
            OutilsVue.erreur(this, "Veuillez sélectionner un titulaire dans la liste.");
            return;
        }
        if (OutilsVue.confirmer(this, "Retirer " + client.getNomComplet() + " des titulaires du compte ?")
                && OutilsVue.executer(this, () -> service.retirerTitulaire(compte.getId(), client.getId()))) {
            rafraichir();
        }
    }
}
