package com.banque.web;

import com.banque.modele.Client;
import com.banque.service.RegleMetierException;

import java.io.IOException;
import java.util.List;

/** Administration des clients : recherche, ajout, modification, suppression. */
final class PagesAdminClients extends Pages {

    @Override
    void enregistrer(Routeur routeur) {
        routeur.get("/admin/clients", Routeur.Acces.ADMIN, this::liste);
        routeur.get("/admin/clients/formulaire", Routeur.Acces.ADMIN, this::afficherFormulaire);
        routeur.post("/admin/clients/enregistrer", Routeur.Acces.ADMIN, this::enregistrerClient);
        routeur.post("/admin/clients/supprimer", Routeur.Acces.ADMIN, this::supprimer);
    }

    private void liste(Requete r) throws IOException {
        List<Client> clients = clientService.rechercher(r.param("q"));
        StringBuilder html = new StringBuilder("<form method=\"get\" action=\"/admin/clients\" class=\"filtres\">")
                .append(Html.champ("Rechercher (nom, prénom, CIN ou email)", "q", r.param("q"), "search", "size=\"30\""))
                .append("<button>Rechercher</button> <a class=\"bouton secondaire\" href=\"/admin/clients\">Tout afficher</a>")
                .append(" <a class=\"bouton\" href=\"/admin/clients/formulaire\">+ Nouveau client</a></form>")
                .append("<p class=\"resume\">").append(clients.size()).append(" client(s)</p>")
                .append(Html.debutTableau("CIN", "Nom", "Prénom", "Email", "Téléphone", "Adresse",
                        "Né(e) le", "Client depuis", "Actions"));
        for (Client c : clients) {
            html.append("<tr>").append(Html.td(c.getCin())).append(Html.td(c.getNom())).append(Html.td(c.getPrenom()))
                    .append(Html.td(c.getEmail())).append(Html.td(c.getTelephone())).append(Html.tdLong(c.getAdresse()))
                    .append(Html.tdDate(c.getDateNaissance()))
                    .append(Html.tdDate(c.getDateCreation() == null ? null : c.getDateCreation().toLocalDate()))
                    .append("<td class=\"actions\"><a class=\"bouton petit secondaire\" href=\"/admin/clients/formulaire?id=")
                    .append(c.getId()).append("\">Modifier</a>")
                    .append(Html.boutonAction("/admin/clients/supprimer", champ("id", c.getId()), "Supprimer",
                            "Supprimer définitivement le client " + c.getNomComplet()
                                    + " ? Son accès à l'espace client sera aussi supprimé.", "petit danger"))
                    .append("</td></tr>");
        }
        html.append(Html.finTableau(clients.size(), "Aucun client trouvé."));
        r.envoyerHtml(200, Html.page(r, "Clients", html.toString()));
    }

    private void afficherFormulaire(Requete r) throws IOException, RegleMetierException {
        Integer id = r.paramEntierOuNull("id");
        Client c = id == null ? new Client() : clientService.trouverParId(id);
        if (c == null) {
            throw new RegleMetierException("Client introuvable.");
        }
        formulaire(r, c, id, null);
    }

    private void formulaire(Requete r, Client c, Integer id, String erreur) throws IOException {
        StringBuilder html = new StringBuilder();
        if (erreur != null) {
            html.append("<div class=\"message erreur\">").append(Html.e(erreur)).append("</div>");
        }
        html.append("<form method=\"post\" action=\"/admin/clients/enregistrer\" class=\"carte formulaire\">")
                .append("<input type=\"hidden\" name=\"id\" value=\"").append(id == null ? "" : id).append("\">")
                .append(Html.champ("CIN (8 chiffres)", "cin", c.getCin(), "text", "required pattern=\"[0-9]{8}\""))
                .append(Html.champ("Nom", "nom", c.getNom(), "text", "required"))
                .append(Html.champ("Prénom", "prenom", c.getPrenom(), "text", "required"))
                .append(Html.champ("Email", "email", c.getEmail(), "email", "required"))
                .append(Html.champ("Téléphone (8 chiffres)", "telephone", c.getTelephone(), "text", "required pattern=\"[0-9]{8}\""))
                .append(Html.champ("Adresse", "adresse", c.getAdresse()))
                .append(Html.champ("Date de naissance", "dateNaissance",
                        c.getDateNaissance() == null ? "" : c.getDateNaissance().toString(), "date", "required"));
        if (id == null) {
            html.append("<fieldset><legend>Accès à l'espace client (facultatif)</legend>")
                    .append(Html.champ("Login", "login", r.param("login")))
                    .append(Html.champ("Mot de passe (6 caractères min.)", "motDePasse", "", "password", ""))
                    .append("</fieldset>");
        }
        html.append("<div><button>Enregistrer</button> <a class=\"bouton secondaire\" href=\"/admin/clients\">Annuler</a></div></form>");
        r.envoyerHtml(200, Html.page(r, id == null ? "Nouveau client" : "Modifier le client", html.toString()));
    }

    private void enregistrerClient(Requete r) throws IOException, RegleMetierException {
        Integer id = r.paramEntierOuNull("id");
        Client c = new Client(r.param("cin"), r.param("nom"), r.param("prenom"), r.param("email"),
                r.param("telephone"), r.param("adresse"), null);
        if (id != null) {
            c.setId(id);
        }
        try {
            c.setDateNaissance(dateOuNull(r.param("dateNaissance"), "date de naissance"));
            if (id == null) {
                clientService.ajouter(c, r.param("login"), r.param("motDePasse"));
                r.succes("Client " + c.getNomComplet() + " ajouté.");
            } else {
                clientService.modifier(c);
                r.succes("Client " + c.getNomComplet() + " modifié.");
            }
            r.rediriger("/admin/clients");
        } catch (RegleMetierException e) {
            formulaire(r, c, id, e.getMessage());
        }
    }

    private void supprimer(Requete r) throws IOException, RegleMetierException {
        try {
            clientService.supprimer(r.paramEntier("id"));
            r.succes("Client supprimé.");
        } catch (RegleMetierException e) {
            r.erreur(e.getMessage());
        }
        r.rediriger("/admin/clients");
    }
}
