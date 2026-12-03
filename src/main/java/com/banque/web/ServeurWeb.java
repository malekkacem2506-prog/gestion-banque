package com.banque.web;

import com.banque.util.ConnexionBD;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.sql.SQLException;

/**
 * Version <b>web</b> de l'application : un petit serveur HTTP, inclus dans le JDK
 * ({@code com.sun.net.httpserver}), sans aucun framework.
 *
 * <p>Il réutilise <b>exactement</b> les mêmes couches service, DAO et modèle que la version Swing :
 * seule la couche de présentation change (package {@code web} au lieu de {@code vue}).
 * C'est l'intérêt de l'architecture en couches.</p>
 *
 * <p>Lancement : {@code java -jar target/gestion-banque.jar --web}, puis ouvrir http://localhost:8080</p>
 */
public final class ServeurWeb {

    private ServeurWeb() {
    }

    public static void main(String[] args) throws IOException {
        demarrer();
    }

    public static void demarrer() throws IOException {
        try {
            ConnexionBD.getInstance().getConnexion();
        } catch (SQLException | IllegalStateException e) {
            System.err.println("Impossible de se connecter à la base de données : " + e.getMessage());
            System.exit(1);
        }

        Routeur routeur = new Routeur();
        new PagesConnexion().enregistrer(routeur);
        new PagesClient().enregistrer(routeur);
        new PagesAdminClients().enregistrer(routeur);
        new PagesAdminComptes().enregistrer(routeur);
        new PagesAdminAutres().enregistrer(routeur);

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer serveur = HttpServer.create(new InetSocketAddress(port), 0);
        serveur.createContext("/", routeur::traiter);
        // Exécuteur null : les requêtes sont traitées UNE PAR UNE. C'est nécessaire car toute
        // l'application partage une seule connexion JDBC (singleton) : deux transactions
        // simultanées sur la même connexion se mélangeraient. (Un vrai site utiliserait un
        // « pool » de connexions : une connexion par requête.)
        serveur.setExecutor(null);
        serveur.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            serveur.stop(0);
            ConnexionBD.getInstance().fermer();
        }));
        System.out.println("Serveur démarré : ouvrez http://localhost:" + port + " dans votre navigateur.");
        System.out.println("(Ctrl + C pour arrêter)");
    }
}
