package com.banque.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Gère l'unique connexion JDBC de l'application (patron de conception <b>Singleton</b>).
 *
 * <p>Pourquoi un singleton ? Ouvrir une connexion MySQL est coûteux (réseau, authentification).
 * L'application étant mono-utilisateur (une fenêtre Swing), une seule connexion partagée suffit.
 * Toutes les classes DAO l'obtiennent via {@code ConnexionBD.getInstance().getConnexion()}.</p>
 *
 * <p>Les paramètres (URL, utilisateur, mot de passe) sont lus dans le fichier
 * {@code db.properties} situé à la racine du projet : rien n'est écrit en dur dans le code.</p>
 *
 * <p><b>Important :</b> les DAO ne doivent jamais fermer cette connexion (seulement leurs
 * {@code PreparedStatement} et {@code ResultSet}), sinon les autres DAO ne pourraient plus l'utiliser.</p>
 */
public final class ConnexionBD {

    /** Nom du fichier de configuration, cherché dans le dossier courant. */
    private static final String FICHIER_CONFIG = "db.properties";

    /** L'instance unique (créée au premier appel de getInstance). */
    private static ConnexionBD instance;

    private final String url;
    private final String utilisateur;
    private final String motDePasse;
    private Connection connexion;

    /** Constructeur privé : personne ne peut faire "new ConnexionBD()" en dehors de cette classe. */
    private ConnexionBD() {
        // Sur un serveur (Docker, hébergeur), la configuration vient des variables d'environnement
        // DB_URL, DB_USER et DB_PASSWORD ; sinon elle est lue dans le fichier db.properties.
        if (System.getenv("DB_URL") != null) {
            this.url = System.getenv("DB_URL");
            this.utilisateur = System.getenv("DB_USER");
            this.motDePasse = System.getenv("DB_PASSWORD");
        } else {
            Properties config = chargerConfiguration();
            this.url = config.getProperty("db.url");
            this.utilisateur = config.getProperty("db.utilisateur");
            this.motDePasse = config.getProperty("db.mot_de_passe");
        }
        if (url == null || utilisateur == null || motDePasse == null) {
            throw new IllegalStateException("Configuration incomplète : renseignez db.url, db.utilisateur et "
                    + "db.mot_de_passe dans " + FICHIER_CONFIG + " (ou DB_URL, DB_USER, DB_PASSWORD).");
        }
    }

    /**
     * Retourne l'instance unique, en la créant si nécessaire.
     * {@code synchronized} évite que deux threads créent deux instances en même temps.
     */
    public static synchronized ConnexionBD getInstance() {
        if (instance == null) {
            instance = new ConnexionBD();
        }
        return instance;
    }

    /**
     * Retourne la connexion ouverte. Si elle n'existe pas encore, ou si elle a été coupée
     * (serveur redémarré, délai d'inactivité dépassé), une nouvelle connexion est ouverte.
     *
     * @throws SQLException si MySQL est inaccessible ou si les identifiants sont faux
     */
    public synchronized Connection getConnexion() throws SQLException {
        if (connexion == null || !connexion.isValid(2)) {
            connexion = DriverManager.getConnection(url, utilisateur, motDePasse);
        }
        return connexion;
    }

    /** Ferme proprement la connexion (appelé à la fermeture de l'application). */
    public synchronized void fermer() {
        if (connexion != null) {
            try {
                connexion.close();
            } catch (SQLException e) {
                System.err.println("Erreur lors de la fermeture de la connexion : " + e.getMessage());
            }
            connexion = null;
        }
    }

    /** Lit le fichier db.properties ; message clair en français s'il est absent. */
    private static Properties chargerConfiguration() {
        Path chemin = Path.of(FICHIER_CONFIG);
        if (!Files.exists(chemin)) {
            throw new IllegalStateException("Fichier " + FICHIER_CONFIG + " introuvable dans "
                    + chemin.toAbsolutePath().getParent()
                    + ". Copiez db.properties.example en db.properties et renseignez vos identifiants MySQL.");
        }
        Properties config = new Properties();
        try (InputStream entree = Files.newInputStream(chemin)) {
            config.load(entree);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire " + FICHIER_CONFIG + " : " + e.getMessage(), e);
        }
        return config;
    }
}
