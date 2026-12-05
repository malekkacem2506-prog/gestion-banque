package com.banque.web;

/**
 * Page d'accueil publique du site (visiteur non connecté) : présentation de la banque,
 * de ses services et de ses garanties, avec un accès direct à l'espace client.
 * Page statique : aucune donnée de la base n'y est affichée.
 */
final class PageAccueil {

    private PageAccueil() {
    }

    static String html() {
        return Html.entete("Accueil") + """
                <body class="accueil">
                <div class="acc-topbar"><div class="acc-largeur">
                  <span>Mini-projet de Génie Logiciel — ISITCOM Sousse</span>
                  <nav><a href="#services">Nos services</a><a href="#garanties">Vos garanties</a><a href="#tester">Tester en ligne</a></nav>
                </div></div>

                <header class="acc-entete"><div class="acc-largeur">
                  <a class="logo acc-logo" href="/"><span class="logo-carre">""" + Html.icone("banque") + """
                  </span><div>Banque<small>Gestion bancaire</small></div></a>
                  <div class="acc-actions">
                    <a class="acc-lien" href="#tester">Tester l'application</a>
                    <a class="acc-bouton" href="/connexion">""" + Html.icone("utilisateurs") + """
                    Accédez à vos comptes</a>
                  </div>
                </div></header>

                <nav class="acc-menu"><div class="acc-largeur">
                  <a href="#services">Comptes et virements</a><a href="#garanties">Sécurité</a>
                  <a href="#chiffres">Le projet en chiffres</a><a href="#tester">Démonstration</a>
                </div></nav>

                <section class="acc-hero"><div class="acc-largeur acc-hero-grille">
                  <div>
                    <p class="acc-surtitre">Votre banque en ligne</p>
                    <h1>Votre argent, bien géré,<br><span>en toute sécurité.</span></h1>
                    <p class="acc-intro">Comptes courants et épargne, virements instantanés, historique complet :
                    suivez vos finances depuis votre ordinateur ou votre téléphone.</p>
                    <div class="acc-cta">
                      <a class="acc-bouton grand" href="/connexion">Accéder à mon espace</a>
                      <a class="acc-bouton secondaire grand" href="#services">Découvrir nos services</a>
                    </div>
                  </div>
                  <div class="acc-visuel" aria-hidden="true">
                    <div class="acc-carte-bancaire">
                      <div class="acc-cb-haut"><span>Banque</span>""" + Html.icone("banque") + """
                      </div>
                      <div class="acc-cb-puce"></div>
                      <div class="acc-cb-numero">SOU-000001</div>
                      <div class="acc-cb-bas"><div><small>Titulaire</small>Amine</div><div><small>Type</small>Courant</div></div>
                    </div>
                    <div class="acc-bulle ok">""" + Html.icone("virement") + """
                    <div><b>Virement accepté</b><small>300,000 TND vers SOU-000013</small></div></div>
                    <div class="acc-bulle refus">""" + Html.icone("bouclier") + """
                    <div><b>Virement refusé</b><small>Découvert autorisé dépassé</small></div></div>
                  </div>
                </div></section>

                <section id="services" class="acc-section"><div class="acc-largeur">
                  <p class="acc-surtitre">Nos services</p>
                  <h2>Tout ce qu'il faut pour gérer vos comptes</h2>
                  <div class="acc-grille4">
                    <article>""" + Html.icone("comptes") + """
                    <h3>Comptes courants et épargne</h3><p>Un découvert autorisé sur le compte courant, des intérêts versés chaque mois sur l'épargne.</p></article>
                    <article>""" + Html.icone("virement") + """
                    <h3>Virements instantanés</h3><p>Vers n'importe quel compte de la banque, avec un contrôle automatique du solde et du plafond.</p></article>
                    <article>""" + Html.icone("historique") + """
                    <h3>Historique détaillé</h3><p>Toutes vos opérations, filtrables par date et par type, triables d'un clic.</p></article>
                    <article>""" + Html.icone("clients") + """
                    <h3>Comptes joints</h3><p>Un même compte peut avoir plusieurs titulaires, chacun avec son propre accès.</p></article>
                  </div>
                </div></section>

                <section id="garanties" class="acc-section acc-sombre"><div class="acc-largeur acc-deux-colonnes">
                  <div>
                    <p class="acc-surtitre">Vos garanties</p>
                    <h2>Cinq règles appliquées à chaque opération</h2>
                    <p>Elles sont vérifiées par l'application avant toute opération, puis une deuxième fois par la base de données.
                    Vos mots de passe ne sont jamais stockés : seule leur empreinte BCrypt est conservée.</p>
                  </div>
                  <ol class="acc-regles">
                    <li><b>Découvert</b>Un retrait ou un virement est refusé s'il dépasse le découvert autorisé.</li>
                    <li><b>Plafond journalier</b>Au plus 2 000 TND sortis par jour d'un même compte.</li>
                    <li><b>Virement atomique</b>Le débit et le crédit réussissent ensemble, ou sont annulés ensemble.</li>
                    <li><b>Compte bloqué</b>Aucune opération sur un compte bloqué ou fermé.</li>
                    <li><b>Intérêts</b>Les comptes épargne reçoivent leurs intérêts une seule fois par mois.</li>
                  </ol>
                </div></section>

                <section id="chiffres" class="acc-chiffres"><div class="acc-largeur">
                  <div><b>6</b><span>tables MySQL</span></div>
                  <div><b>5</b><span>règles de gestion</span></div>
                  <div><b>66</b><span>tests automatisés</span></div>
                  <div><b>2</b><span>interfaces : bureau et web</span></div>
                </div></section>

                <section id="tester" class="acc-section"><div class="acc-largeur acc-tester">
                  <div>
                    <p class="acc-surtitre">Démonstration</p>
                    <h2>Testez l'application vous-même</h2>
                    <p>Scannez le QR code avec votre téléphone, ou cliquez sur « Accédez à vos comptes », puis connectez-vous avec un compte de démonstration :</p>
                    <div class="acc-comptes-demo">
                      <div><small>Espace client</small><code>amine</code> / <code>Client@123</code></div>
                      <div><small>Espace administrateur</small><code>admin</code> / <code>Admin@123</code></div>
                    </div>
                    <p class="acc-astuce">Essayez un virement de 100 TND depuis le compte SOU-000002 : il sera refusé, car le découvert autorisé serait dépassé.</p>
                    <a class="acc-bouton grand" href="/connexion">Se connecter</a>
                  </div>
                  <figure class="acc-qr"><img src="/static/qr.png" alt="QR code vers ce site" width="220" height="220">
                  <figcaption>Scannez-moi</figcaption></figure>
                </div></section>

                <footer class="acc-pied"><div class="acc-largeur">
                  <div class="logo"><span class="logo-carre">""" + Html.icone("banque") + """
                  </span><div>Banque<small>Gestion bancaire</small></div></div>
                  <p>Mini-projet de Génie Logiciel — ISITCOM Sousse, Licence 2.<br>
                  Ahmed El Barez · Malek Kacem · Ayoub Babay Rouis</p>
                  <a href="https://github.com/malekkacem2506-prog/gestion-banque">Code source sur GitHub</a>
                </div></footer>
                </body></html>
                """;
    }
}
