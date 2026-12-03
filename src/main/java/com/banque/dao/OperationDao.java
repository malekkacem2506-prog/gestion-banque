package com.banque.dao;

import com.banque.modele.CritereOperation;
import com.banque.modele.Operation;
import com.banque.modele.TypeOperation;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Accès aux données de la table operation.
 * <p>modifier() et supprimer() existent pour que le CRUD soit complet, mais l'application ne les
 * utilise pas : dans une banque, l'historique des opérations ne doit jamais être modifié.</p>
 */
public interface OperationDao extends Dao<Operation> {

    /** Recherche multicritère, triée de la plus récente à la plus ancienne. */
    List<Operation> filtrer(CritereOperation critere) throws SQLException;

    /** Total des retraits et virements émis par ce compte pendant la journée donnée (règle du plafond). */
    BigDecimal totalDebitsDuJour(int idCompte, LocalDate jour) throws SQLException;

    /** Vrai si des intérêts ont déjà été versés sur ce compte pendant le mois donné. */
    boolean interetsDejaVerses(int idCompte, YearMonth mois) throws SQLException;

    /** Nombre d'opérations où le compte apparaît (source ou destination). */
    int compterParCompte(int idCompte) throws SQLException;

    Map<TypeOperation, Integer> compterParType() throws SQLException;

    Map<TypeOperation, BigDecimal> sommeParType() throws SQLException;
}
