package com.banque.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Hachage et vérification des mots de passe avec l'algorithme <b>BCrypt</b>.
 *
 * <p>Un mot de passe n'est <b>jamais</b> stocké en clair : on stocke uniquement son hash.
 * BCrypt ajoute automatiquement un <i>sel</i> aléatoire : deux utilisateurs ayant le même
 * mot de passe auront donc deux hashs différents. Le sel est stocké à l'intérieur du hash
 * (format {@code $2a$10$<sel 22 car.><hash 31 car.>}), il n'y a pas de colonne séparée.</p>
 */
public final class MotDePasseUtil {

    /** Coût de BCrypt : 2^10 itérations. Plus il est élevé, plus une attaque par force brute est lente. */
    private static final int COUT = 10;

    private MotDePasseUtil() {
        // Classe utilitaire : pas d'instance
    }

    /**
     * Calcule le hash BCrypt d'un mot de passe en clair.
     *
     * @param motDePasseClair le mot de passe saisi par l'utilisateur
     * @return le hash (60 caractères) à enregistrer dans la colonne mot_de_passe_hash
     */
    public static String hacher(String motDePasseClair) {
        if (motDePasseClair == null || motDePasseClair.isEmpty()) {
            throw new IllegalArgumentException("Le mot de passe ne peut pas être vide.");
        }
        return BCrypt.hashpw(motDePasseClair, BCrypt.gensalt(COUT));
    }

    /**
     * Vérifie qu'un mot de passe en clair correspond au hash stocké.
     * BCrypt relit le sel contenu dans le hash, re-hache le mot de passe et compare.
     *
     * @return true si le mot de passe est correct, false sinon (y compris si le hash est invalide)
     */
    public static boolean verifier(String motDePasseClair, String hashStocke) {
        if (motDePasseClair == null || hashStocke == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasseClair, hashStocke);
        } catch (IllegalArgumentException e) {
            // Le texte stocké n'est pas un hash BCrypt valide
            return false;
        }
    }
}
