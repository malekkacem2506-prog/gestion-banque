package com.banque.web;

import com.banque.modele.Agence;
import com.banque.modele.Client;
import com.banque.modele.Compte;
import com.banque.service.AgenceService;
import com.banque.service.ClientService;
import com.banque.service.CompteService;
import com.banque.service.OperationService;
import com.banque.service.RegleMetierException;
import com.banque.service.UtilisateurService;
import com.banque.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Base commune des groupes de pages : accès aux services et petites fonctions de conversion.
 * Comme la vue Swing, les pages web n'appellent QUE la couche service (jamais un DAO ni du SQL).
 */
abstract class Pages {

    protected final ClientService clientService = new ClientService();
    protected final CompteService compteService = new CompteService();
    protected final OperationService operationService = new OperationService();
    protected final AgenceService agenceService = new AgenceService();
    protected final UtilisateurService utilisateurService = new UtilisateurService();

    /** Déclare les adresses gérées par ce groupe de pages. */
    abstract void enregistrer(Routeur routeur);

    /** Options d'une liste déroulante à partir d'une énumération (nom → libellé). */
    static <E extends Enum<E>> Map<String, String> options(E[] valeurs, String libelleTous) {
        Map<String, String> options = new LinkedHashMap<>();
        if (libelleTous != null) {
            options.put("", libelleTous);
        }
        for (E v : valeurs) {
            options.put(v.name(), v.toString());
        }
        return options;
    }

    Map<String, String> optionsAgences(String libelleTous) {
        Map<String, String> options = new LinkedHashMap<>();
        if (libelleTous != null) {
            options.put("", libelleTous);
        }
        for (Agence a : agenceService.lister()) {
            options.put(String.valueOf(a.getId()), a.toString());
        }
        return options;
    }

    Map<String, String> optionsClients(String libelleAucun) {
        Map<String, String> options = new LinkedHashMap<>();
        if (libelleAucun != null) {
            options.put("", libelleAucun);
        }
        for (Client c : clientService.lister()) {
            options.put(String.valueOf(c.getId()), c.toString());
        }
        return options;
    }

    static Map<String, String> optionsComptes(List<Compte> comptes, String libelleTous) {
        Map<String, String> options = new LinkedHashMap<>();
        if (libelleTous != null) {
            options.put("", libelleTous);
        }
        for (Compte c : comptes) {
            options.put(String.valueOf(c.getId()), c.toString());
        }
        return options;
    }

    /** Valeur d'une énumération à partir de son nom ; null si vide. */
    static <E extends Enum<E>> E enumOuNull(Class<E> type, String nom) throws RegleMetierException {
        if (nom == null || nom.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, nom);
        } catch (IllegalArgumentException e) {
            throw new RegleMetierException("Valeur invalide : " + nom);
        }
    }

    /** Montant saisi (virgule ou point acceptés) ; null si vide. */
    static BigDecimal montantOuNull(String texte, String nomChamp) throws RegleMetierException {
        if (ValidationUtil.estVide(texte)) {
            return null;
        }
        BigDecimal montant = ValidationUtil.lireMontant(texte);
        if (montant == null) {
            throw new RegleMetierException("Le champ « " + nomChamp + " » doit être un nombre.");
        }
        return montant;
    }

    /** Date d'un champ HTML de type date (format aaaa-mm-jj) ; null si vide. */
    static LocalDate dateOuNull(String texte, String nomChamp) throws RegleMetierException {
        if (ValidationUtil.estVide(texte)) {
            return null;
        }
        try {
            return LocalDate.parse(texte.trim());
        } catch (DateTimeParseException e) {
            throw new RegleMetierException("La date « " + nomChamp + " » est invalide.");
        }
    }

    /** Options dans l'ordre donné : choix("cle1", "texte1", "cle2", "texte2"…). */
    static Map<String, String> choix(String... clesEtTextes) {
        Map<String, String> options = new LinkedHashMap<>();
        for (int i = 0; i < clesEtTextes.length; i += 2) {
            options.put(clesEtTextes[i], clesEtTextes[i + 1]);
        }
        return options;
    }

    static Map<String, String> champ(String nom, Object valeur) {
        return Map.of(nom, String.valueOf(valeur));
    }
}
