package com.banque.util;

/**
 * Petit outil en ligne de commande qui affiche le hash BCrypt d'un ou plusieurs mots de passe.
 * Il a servi à produire les hashs du fichier sql/donnees_test.sql.
 *
 * <p>Utilisation :
 * {@code mvn -q compile exec:java -Dexec.mainClass=com.banque.util.GenerateurHash -Dexec.args="motDePasse1 motDePasse2"}</p>
 */
public final class GenerateurHash {

    private GenerateurHash() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage : GenerateurHash <motDePasse> [autreMotDePasse ...]");
            return;
        }
        for (String motDePasse : args) {
            System.out.println(motDePasse + " -> " + MotDePasseUtil.hacher(motDePasse));
        }
    }
}
