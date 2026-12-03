package com.banque.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du hachage BCrypt (n'ont pas besoin de la base de données).
 */
class MotDePasseUtilTest {

    @Test
    void leHashNeContientPasLeMotDePasse() {
        String hash = MotDePasseUtil.hacher("Client@123");
        assertFalse(hash.contains("Client@123"));
        assertTrue(hash.startsWith("$2a$10$"), "Format BCrypt attendu");
        assertEquals(60, hash.length(), "Un hash BCrypt fait toujours 60 caractères");
    }

    @Test
    void leBonMotDePasseEstAccepte() {
        String hash = MotDePasseUtil.hacher("Client@123");
        assertTrue(MotDePasseUtil.verifier("Client@123", hash));
    }

    @Test
    void unMauvaisMotDePasseEstRefuse() {
        String hash = MotDePasseUtil.hacher("Client@123");
        assertFalse(MotDePasseUtil.verifier("client@123", hash));
        assertFalse(MotDePasseUtil.verifier("' OR 1=1 --", hash));
    }

    @Test
    void leSelDonneDeuxHashsDifferentsPourLeMemeMotDePasse() {
        String hash1 = MotDePasseUtil.hacher("Client@123");
        String hash2 = MotDePasseUtil.hacher("Client@123");
        assertNotEquals(hash1, hash2);
        // ... et pourtant les deux sont valides
        assertTrue(MotDePasseUtil.verifier("Client@123", hash1));
        assertTrue(MotDePasseUtil.verifier("Client@123", hash2));
    }

    @Test
    void unHashInvalideEstRefuseSansPlantage() {
        assertFalse(MotDePasseUtil.verifier("Client@123", "Client@123"));
        assertFalse(MotDePasseUtil.verifier(null, "x"));
    }

    @Test
    void unMotDePasseVideEstInterdit() {
        assertThrows(IllegalArgumentException.class, () -> MotDePasseUtil.hacher(""));
    }
}
