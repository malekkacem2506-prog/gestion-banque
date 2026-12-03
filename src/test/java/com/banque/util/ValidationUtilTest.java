package com.banque.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests des contrôles de saisie (sans base de données). */
class ValidationUtilTest {

    @Test
    void cin() {
        assertTrue(ValidationUtil.cinValide("08123456"));
        assertFalse(ValidationUtil.cinValide("8123456"));
        assertFalse(ValidationUtil.cinValide("0812345a"));
        assertFalse(ValidationUtil.cinValide(null));
    }

    @Test
    void email() {
        assertTrue(ValidationUtil.emailValide("amine.bensalah@mail.tn"));
        assertFalse(ValidationUtil.emailValide("amine@"));
        assertFalse(ValidationUtil.emailValide("amine.mail.tn"));
        assertFalse(ValidationUtil.emailValide("a@b"));
    }

    @Test
    void montants() {
        assertEquals(new BigDecimal("1500.250"), ValidationUtil.lireMontant("1 500,250"));
        assertEquals(new BigDecimal("20.5"), ValidationUtil.lireMontant("20.5"));
        assertNull(ValidationUtil.lireMontant("abc"));
        assertNull(ValidationUtil.lireMontant(""));
        assertTrue(ValidationUtil.montantValide(new BigDecimal("0.001")));
        assertTrue(ValidationUtil.montantValide(new BigDecimal("10.5000")));
        assertFalse(ValidationUtil.montantValide(new BigDecimal("0.0001")));
        assertFalse(ValidationUtil.montantValide(BigDecimal.ZERO));
        assertFalse(ValidationUtil.montantValide(new BigDecimal("-3")));
    }

    @Test
    void dates() {
        assertEquals(LocalDate.of(2026, 12, 3), ValidationUtil.lireDate("03/12/2026"));
        assertNull(ValidationUtil.lireDate("31/02/2026"), "Le 31 février n'existe pas");
        assertNull(ValidationUtil.lireDate("2026-12-03"));
    }

    @Test
    void formatFrancais() {
        assertEquals("1 234,500 TND", FormatUtil.montant(new BigDecimal("1234.5")));
        assertEquals("-320,000 TND", FormatUtil.montant(new BigDecimal("-320")));
        assertEquals("3,50 %", FormatUtil.pourcentage(new BigDecimal("0.035")));
    }
}
