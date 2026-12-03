package com.banque.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Mise en forme française des montants, taux et dates pour l'affichage. */
public final class FormatUtil {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FormatUtil() {
    }

    /** Nouveau formateur à chaque appel : DecimalFormat n'est pas utilisable par plusieurs threads à la fois. */
    private static DecimalFormat formateur(String motif) {
        DecimalFormatSymbols symboles = new DecimalFormatSymbols();
        symboles.setDecimalSeparator(',');
        symboles.setGroupingSeparator(' ');
        DecimalFormat format = new DecimalFormat(motif, symboles);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format;
    }

    /** 1234.5 → « 1 234,500 » (3 décimales : le dinar compte 1000 millimes). */
    public static String nombre(BigDecimal valeur) {
        return valeur == null ? "" : formateur("#,##0.000").format(valeur);
    }

    /** 1234.5 → « 1 234,500 TND ». */
    public static String montant(BigDecimal valeur) {
        return valeur == null ? "" : nombre(valeur) + " TND";
    }

    /** Taux décimal → pourcentage : 0.035 → « 3,50 % ». */
    public static String pourcentage(BigDecimal taux) {
        return taux == null ? "" : formateur("0.00").format(taux.multiply(BigDecimal.valueOf(100))) + " %";
    }

    public static String date(LocalDate date) {
        return date == null ? "" : date.format(DATE);
    }

    public static String dateHeure(LocalDateTime dateHeure) {
        return dateHeure == null ? "" : dateHeure.format(DATE_HEURE);
    }
}
