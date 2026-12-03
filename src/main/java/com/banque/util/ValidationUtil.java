package com.banque.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

/**
 * Contrôles de format des saisies (champ vide, email, CIN, téléphone, montant, date).
 * Utilisée par la vue (pour prévenir l'utilisateur tout de suite) et par les services
 * (pour ne jamais faire confiance aux données reçues).
 */
public final class ValidationUtil {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern HUIT_CHIFFRES = Pattern.compile("^\\d{8}$");
    private static final Pattern LOGIN = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");

    /** Format des dates saisies : jj/mm/aaaa. STRICT refuse les dates impossibles comme le 31/02. */
    public static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private ValidationUtil() {
    }

    public static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }

    public static boolean emailValide(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    /** La CIN tunisienne comporte exactement 8 chiffres. */
    public static boolean cinValide(String cin) {
        return cin != null && HUIT_CHIFFRES.matcher(cin.trim()).matches();
    }

    /** Numéro tunisien : 8 chiffres. */
    public static boolean telephoneValide(String telephone) {
        return telephone != null && HUIT_CHIFFRES.matcher(telephone.trim()).matches();
    }

    /** Login : 3 à 50 caractères parmi lettres, chiffres, point, tiret, souligné. */
    public static boolean loginValide(String login) {
        return login != null && LOGIN.matcher(login).matches();
    }

    /**
     * Convertit un texte saisi en montant. Accepte la virgule ou le point et ignore les espaces :
     * « 1 500,250 » → 1500.250.
     *
     * @return le montant, ou null si le texte n'est pas un nombre
     */
    public static BigDecimal lireMontant(String texte) {
        if (estVide(texte)) {
            return null;
        }
        try {
            // On retire les espaces (y compris insécables) puis on accepte la virgule française
            String nettoye = texte.replace(" ", "").replace(" ", "").replace(" ", "").replace(',', '.');
            return new BigDecimal(nettoye);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Un montant d'opération doit être strictement positif, avec au plus 3 décimales (millimes). */
    public static boolean montantValide(BigDecimal montant) {
        return montant != null && montant.signum() > 0 && montant.stripTrailingZeros().scale() <= 3;
    }

    /**
     * Convertit une date saisie au format jj/mm/aaaa.
     *
     * @return la date, ou null si le format est incorrect ou la date impossible
     */
    public static LocalDate lireDate(String texte) {
        if (estVide(texte)) {
            return null;
        }
        try {
            return LocalDate.parse(texte.trim(), FORMAT_DATE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
