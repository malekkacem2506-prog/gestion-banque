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

    /** Icônes (tracés SVG au style « trait », dessinés dans un carré de 24 × 24). */
    private static final Map<String, String> ICONES = Map.ofEntries(
            Map.entry("clients", "<path d=\"M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2\"/><circle cx=\"9\" cy=\"7\" r=\"4\"/><path d=\"M23 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75\"/>"),
            Map.entry("comptes", "<rect x=\"2\" y=\"5\" width=\"20\" height=\"14\" rx=\"2\"/><path d=\"M2 10h20\"/>"),
            Map.entry("operations", "<path d=\"M17 1l4 4-4 4\"/><path d=\"M3 11V9a4 4 0 0 1 4-4h14\"/><path d=\"M7 23l-4-4 4-4\"/><path d=\"M21 13v2a4 4 0 0 1-4 4H3\"/>"),
            Map.entry("agences", "<path d=\"M3 21h18M5 21V9l7-5 7 5v12\"/><path d=\"M9 21v-6h6v6\"/>"),
            Map.entry("utilisateurs", "<rect x=\"3\" y=\"11\" width=\"18\" height=\"11\" rx=\"2\"/><path d=\"M7 11V7a5 5 0 0 1 10 0v4\"/>"),
            Map.entry("statistiques", "<path d=\"M18 20V10M12 20V4M6 20v-6\"/>"),
            Map.entry("virement", "<path d=\"M22 2L11 13\"/><path d=\"M22 2l-7 20-4-9-9-4 20-7z\"/>"),
            Map.entry("historique", "<circle cx=\"12\" cy=\"12\" r=\"10\"/><path d=\"M12 6v6l4 2\"/>"),
            Map.entry("profil", "<path d=\"M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2\"/><circle cx=\"12\" cy=\"7\" r=\"4\"/>"),
            Map.entry("cle", "<circle cx=\"7.5\" cy=\"15.5\" r=\"5.5\"/><path d=\"M21 2l-9.6 9.6M15.5 7.5l3 3L22 7l-3-3\"/>"),
            Map.entry("sortie", "<path d=\"M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4\"/><path d=\"M16 17l5-5-5-5M21 12H9\"/>"),
            Map.entry("bouclier", "<path d=\"M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z\"/>"),
            Map.entry("eclair", "<path d=\"M13 2L3 14h9l-1 8 10-12h-9l1-8z\"/>"),
            Map.entry("banque", "<path d=\"M3 10l9-6 9 6M5 10v9M19 10v9M9 10v9M15 10v9M3 21h18\"/>"));

    static String icone(String nom) {
        return "<svg class=\"icone\" viewBox=\"0 0 24 24\" aria-hidden=\"true\">" + ICONES.getOrDefault(nom, "") + "</svg>";
    }

    /** Début commun de tous les documents HTML. */
    static String entete(String titre) {
        return """
                <!DOCTYPE html>
                <html lang="fr">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>""" + e(titre) + """
                 — Banque</title>
                <link rel="stylesheet" href="/static/style.css">
                <script src="/static/tri.js" defer></script>
                </head>
                <body>
                """;
    }

    /** Page complète : barre latérale (selon le rôle), en-tête avec le titre, puis le contenu. */
    static String page(Requete r, String titre, String contenu) {
        Utilisateur u = r.utilisateur();
        StringBuilder html = new StringBuilder(entete(titre));
        String[] message = r.prendreMessage();
        String bandeauMessage = message == null ? ""
                : "<div class=\"message " + e(message[0]) + "\">" + e(message[1]) + "</div>";
        if (u == null) {
            // Pages d'erreur affichées sans être connecté
            return html.append("<main class=\"simple\"><h1>").append(e(titre)).append("</h1>").append(bandeauMessage)
                    .append(contenu).append("</main></body></html>").toString();
        }

        String[][] liens = u.estAdmin()
                ? new String[][]{{"/admin/clients", "Clients", "clients"}, {"/admin/comptes", "Comptes", "comptes"},
                {"/admin/operations", "Opérations", "operations"}, {"/admin/agences", "Agences", "agences"},
                {"/admin/utilisateurs", "Utilisateurs", "utilisateurs"},
                {"/admin/statistiques", "Statistiques", "statistiques"}}
                : new String[][]{{"/client/comptes", "Mes comptes", "comptes"}, {"/client/virement", "Virement", "virement"},
                {"/client/historique", "Historique", "historique"}, {"/client/coordonnees", "Mes coordonnées", "profil"}};

        html.append("<div class=\"app\"><aside class=\"barre-laterale\">")
                .append("<div class=\"logo\"><span class=\"logo-carre\">").append(icone("banque")).append("</span>")
                .append("<div>Banque<small>").append(u.estAdmin() ? "Espace administrateur" : "Espace client")
                .append("</small></div></div><nav class=\"navigation\"><div class=\"rubrique\">Menu</div>");
        for (String[] lien : liens) {
            boolean actif = r.chemin().startsWith(lien[0]);
            html.append("<a href=\"").append(lien[0]).append("\"").append(actif ? " class=\"actif\"" : "").append(">")
                    .append(icone(lien[2])).append(lien[1]).append("</a>");
        }
        html.append("</nav><div class=\"profil\"><span class=\"avatar\">").append(e(u.getLogin().substring(0, 1)))
                .append("</span><div class=\"profil-texte\"><b>").append(e(u.getLogin())).append("</b><span>")
                .append(e(u.getRole())).append("</span></div>")
                .append("<a href=\"/mot-de-passe\" title=\"Changer mon mot de passe\">").append(icone("cle")).append("</a>")
                .append("<form method=\"post\" action=\"/deconnexion\" class=\"en-ligne\">")
                .append("<button title=\"Déconnexion\">").append(icone("sortie")).append("</button></form></div></aside>")
                .append("<div class=\"contenu\"><header class=\"entete\"><h1>").append(e(titre)).append("</h1>")
                .append("<span class=\"date\">").append(e(FormatUtil.date(LocalDate.now()))).append("</span></header><main>")
                .append(bandeauMessage).append(contenu).append("</main></div></div></body></html>");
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

    /** Cellule de texte long (adresse, titulaires, libellé) : peut passer à la ligne. */
    static String tdLong(Object texte) {
        return "<td class=\"long\">" + e(texte) + "</td>";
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
