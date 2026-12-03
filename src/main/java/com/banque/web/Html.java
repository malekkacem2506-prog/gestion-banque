package com.banque.web;

import com.banque.modele.Utilisateur;
import com.banque.util.FormatUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Fabrication des pages HTML.
 *
 * <p><b>Sécurité (XSS) :</b> toute donnée affichée passe par {@link #e(Object)}, qui remplace
 * {@code < > & " '} par leurs codes HTML. Si un client s'appelait {@code <script>…</script>},
 * le navigateur afficherait ce texte au lieu de l'exécuter.</p>
 */
final class Html {

    private Html() {
    }

    /** Échappe un texte pour l'insérer sans danger dans une page HTML. */
    static String e(Object valeur) {
        if (valeur == null) {
            return "";
        }
        String texte = valeur.toString();
        StringBuilder sortie = new StringBuilder(texte.length());
        for (char c : texte.toCharArray()) {
            switch (c) {
                case '<' -> sortie.append("&lt;");
                case '>' -> sortie.append("&gt;");
                case '&' -> sortie.append("&amp;");
                case '"' -> sortie.append("&quot;");
                case '\'' -> sortie.append("&#39;");
                default -> sortie.append(c);
            }
        }
        return sortie.toString();
    }

    // =====================================================================
    //  Gabarit commun à toutes les pages
    // =====================================================================

    static String page(Requete r, String titre, String contenu) {
        Utilisateur u = r.utilisateur();
        StringBuilder html = new StringBuilder("""
                <!DOCTYPE html>
                <html lang="fr">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>""").append(e(titre)).append("""
                 — Gestion d'une Banque</title>
                <link rel="stylesheet" href="/static/style.css">
                <script src="/static/tri.js" defer></script>
                </head>
                <body>
                """);
        if (u != null) {
            html.append("<header class=\"bandeau\"><div class=\"marque\">Banque — ")
                    .append(u.estAdmin() ? "Espace administrateur" : "Espace client").append("</div><nav>");
            String[][] liens = u.estAdmin()
                    ? new String[][]{{"/admin/clients", "Clients"}, {"/admin/comptes", "Comptes"},
                    {"/admin/operations", "Opérations"}, {"/admin/agences", "Agences"},
                    {"/admin/utilisateurs", "Utilisateurs"}, {"/admin/statistiques", "Statistiques"}}
                    : new String[][]{{"/client/comptes", "Mes comptes"}, {"/client/virement", "Virement"},
                    {"/client/historique", "Historique"}, {"/client/coordonnees", "Mes coordonnées"}};
            for (String[] lien : liens) {
                boolean actif = r.chemin().startsWith(lien[0]);
                html.append("<a href=\"").append(lien[0]).append("\"").append(actif ? " class=\"actif\"" : "")
                        .append(">").append(lien[1]).append("</a>");
            }
            html.append("</nav><div class=\"session\">Connecté : <b>").append(e(u.getLogin())).append("</b>")
                    .append(" · <a href=\"/mot-de-passe\">Mot de passe</a>")
                    .append("<form method=\"post\" action=\"/deconnexion\" class=\"en-ligne\">")
                    .append("<button class=\"secondaire\">Déconnexion</button></form></div></header>");
        }
        html.append("<main><h1>").append(e(titre)).append("</h1>");
        String[] message = r.prendreMessage();
        if (message != null) {
            html.append("<div class=\"message ").append(e(message[0])).append("\">").append(e(message[1])).append("</div>");
        }
        html.append(contenu).append("</main></body></html>");
        return html.toString();
    }

    // =====================================================================
    //  Tableaux (triables par clic sur l'en-tête grâce à tri.js)
    // =====================================================================

    static String debutTableau(String... colonnes) {
        StringBuilder html = new StringBuilder("<div class=\"tableau\"><table class=\"triable\"><thead><tr>");
        for (String c : colonnes) {
            html.append("<th>").append(e(c)).append("</th>");
        }
        return html.append("</tr></thead><tbody>").toString();
    }

    static String finTableau(int nbLignes, String vide) {
        return "</tbody></table>" + (nbLignes == 0 ? "<p class=\"vide\">" + e(vide) + "</p>" : "") + "</div>";
    }

    static String td(Object texte) {
        return "<td>" + e(texte) + "</td>";
    }

    /** Montant aligné à droite, rouge s'il est négatif ; data-valeur sert au tri numérique. */
    static String tdMontant(BigDecimal montant) {
        if (montant == null) {
            return "<td></td>";
        }
        return "<td class=\"nombre" + (montant.signum() < 0 ? " negatif" : "") + "\" data-valeur=\""
                + montant.toPlainString() + "\">" + e(FormatUtil.nombre(montant)) + "</td>";
    }

    static String tdDate(LocalDate date) {
        return "<td data-valeur=\"" + e(date) + "\">" + e(FormatUtil.date(date)) + "</td>";
    }

    static String tdDateHeure(LocalDateTime date) {
        return "<td data-valeur=\"" + e(date) + "\">" + e(FormatUtil.dateHeure(date)) + "</td>";
    }

    // =====================================================================
    //  Formulaires
    // =====================================================================

    static String champ(String libelle, String nom, String valeur) {
        return champ(libelle, nom, valeur, "text", "");
    }

    static String champ(String libelle, String nom, String valeur, String type, String attributs) {
        return "<label>" + e(libelle) + "<input type=\"" + type + "\" name=\"" + nom + "\" value=\"" + e(valeur)
                + "\" " + attributs + "></label>";
    }

    /** Liste déroulante ; options = valeur → texte affiché. */
    static String liste(String libelle, String nom, Map<String, String> options, String selection) {
        StringBuilder html = new StringBuilder("<label>").append(e(libelle)).append("<select name=\"").append(nom).append("\">");
        for (var option : options.entrySet()) {
            html.append("<option value=\"").append(e(option.getKey())).append("\"")
                    .append(option.getKey().equals(selection) ? " selected" : "")
                    .append(">").append(e(option.getValue())).append("</option>");
        }
        return html.append("</select></label>").toString();
    }

    /**
     * Petit formulaire contenant un seul bouton (bloquer, supprimer…). Une action qui modifie des
     * données utilise toujours POST, jamais un simple lien GET.
     *
     * @param confirmation question posée avant l'envoi (null = pas de confirmation)
     */
    static String boutonAction(String action, Map<String, String> champsCaches, String texte,
                               String confirmation, String classe) {
        StringBuilder html = new StringBuilder("<form method=\"post\" action=\"").append(action).append("\" class=\"en-ligne\"");
        if (confirmation != null) {
            html.append(" onsubmit=\"return confirm('").append(e(confirmation.replace("'", "’"))).append("')\"");
        }
        html.append(">");
        for (var champ : champsCaches.entrySet()) {
            html.append("<input type=\"hidden\" name=\"").append(e(champ.getKey())).append("\" value=\"")
                    .append(e(champ.getValue())).append("\">");
        }
        return html.append("<button class=\"").append(classe).append("\">").append(e(texte)).append("</button></form>").toString();
    }
}
