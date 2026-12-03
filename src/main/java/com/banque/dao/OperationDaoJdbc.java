package com.banque.dao;

import com.banque.modele.CritereOperation;
import com.banque.modele.Operation;
import com.banque.modele.TypeOperation;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Implémentation JDBC de {@link OperationDao}. */
public class OperationDaoJdbc extends DaoJdbcBase implements OperationDao {

    private static final String SQL_INSERER = """
            INSERT INTO operation (type, montant, date_operation, id_compte_source, id_compte_destination, libelle)
            VALUES (?, ?, ?, ?, ?, ?)""";
    private static final String SQL_MODIFIER = """
            UPDATE operation SET type = ?, montant = ?, date_operation = ?, id_compte_source = ?,
                                 id_compte_destination = ?, libelle = ?
            WHERE id = ?""";
    private static final String SQL_SUPPRIMER = "DELETE FROM operation WHERE id = ?";

    /** Jointures pour afficher les numéros de compte au lieu des identifiants. */
    private static final String SQL_SELECT = """
            SELECT o.id, o.type, o.montant, o.date_operation, o.id_compte_source, o.id_compte_destination,
                   o.libelle, cs.numero AS numero_source, cd.numero AS numero_destination
            FROM operation o
            JOIN compte cs ON cs.id = o.id_compte_source
            LEFT JOIN compte cd ON cd.id = o.id_compte_destination""";

    private static final String ORDRE = " ORDER BY o.date_operation DESC, o.id DESC";

    @Override
    public int ajouter(Operation op) throws SQLException {
        int id = executerInsertion(SQL_INSERER, parametres(op.getType(), op.getMontant(),
                op.getDateOperation() != null ? op.getDateOperation() : LocalDateTime.now(),
                op.getIdCompteSource(), op.getIdCompteDestination(), op.getLibelle()));
        op.setId(id);
        return id;
    }

    @Override
    public boolean modifier(Operation op) throws SQLException {
        return executerMiseAJour(SQL_MODIFIER, parametres(op.getType(), op.getMontant(), op.getDateOperation(),
                op.getIdCompteSource(), op.getIdCompteDestination(), op.getLibelle(), op.getId())) == 1;
    }

    @Override
    public boolean supprimer(int id) throws SQLException {
        return executerMiseAJour(SQL_SUPPRIMER, parametres(id)) == 1;
    }

    @Override
    public Operation trouverParId(int id) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE o.id = ?", parametres(id), this::lire);
    }

    @Override
    public List<Operation> trouverTous() throws SQLException {
        return executerRequete(SQL_SELECT + ORDRE, parametres(), this::lire);
    }

    @Override
    public List<Operation> filtrer(CritereOperation critere) throws SQLException {
        StringBuilder sql = new StringBuilder(SQL_SELECT).append(" WHERE 1 = 1");
        List<Object> params = parametres();

        if (critere.getIdCompte() != null) {
            sql.append(" AND (o.id_compte_source = ? OR o.id_compte_destination = ?)");
            params.add(critere.getIdCompte());
            params.add(critere.getIdCompte());
        }
        if (critere.getIdClient() != null) {
            // Restreint aux comptes dont le client est titulaire (espace client)
            sql.append(" ").append("""
                     AND (o.id_compte_source IN (SELECT id_compte FROM titulaire_compte WHERE id_client = ?)
                       OR o.id_compte_destination IN (SELECT id_compte FROM titulaire_compte WHERE id_client = ?))""");
            params.add(critere.getIdClient());
            params.add(critere.getIdClient());
        }
        if (critere.getDateDebut() != null) {
            sql.append(" AND o.date_operation >= ?");
            params.add(critere.getDateDebut().atStartOfDay());
        }
        if (critere.getDateFin() != null) {
            // « jusqu'au 15/10 inclus » = strictement avant le 16/10 à 00:00
            sql.append(" AND o.date_operation < ?");
            params.add(critere.getDateFin().plusDays(1).atStartOfDay());
        }
        if (critere.getType() != null) {
            sql.append(" AND o.type = ?");
            params.add(critere.getType());
        }
        if (critere.getMontantMin() != null) {
            sql.append(" AND o.montant >= ?");
            params.add(critere.getMontantMin());
        }
        if (critere.getMontantMax() != null) {
            sql.append(" AND o.montant <= ?");
            params.add(critere.getMontantMax());
        }
        sql.append(ORDRE);
        return executerRequete(sql.toString(), params, this::lire);
    }

    @Override
    public BigDecimal totalDebitsDuJour(int idCompte, LocalDate jour) throws SQLException {
        // Intervalle [jour 00:00 ; lendemain 00:00[ : permet à MySQL d'utiliser l'index (id_compte_source, date_operation)
        String sql = """
                SELECT COALESCE(SUM(montant), 0) FROM operation
                WHERE id_compte_source = ?
                  AND type IN ('RETRAIT', 'VIREMENT')
                  AND date_operation >= ? AND date_operation < ?""";
        return executerCalcul(sql, parametres(idCompte, jour.atStartOfDay(), jour.plusDays(1).atStartOfDay()));
    }

    @Override
    public boolean interetsDejaVerses(int idCompte, YearMonth mois) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM operation
                WHERE id_compte_source = ? AND type = 'INTERET'
                  AND date_operation >= ? AND date_operation < ?""";
        return executerCalcul(sql, parametres(idCompte, mois.atDay(1).atStartOfDay(),
                mois.plusMonths(1).atDay(1).atStartOfDay())).intValue() > 0;
    }

    @Override
    public int compterParCompte(int idCompte) throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM operation WHERE id_compte_source = ? OR id_compte_destination = ?",
                parametres(idCompte, idCompte)).intValue();
    }

    @Override
    public Map<TypeOperation, Integer> compterParType() throws SQLException {
        Map<TypeOperation, Integer> resultat = new EnumMap<>(TypeOperation.class);
        for (TypeOperation t : TypeOperation.values()) {
            resultat.put(t, 0);
        }
        executerRequete("SELECT type, COUNT(*) AS nb FROM operation GROUP BY type", parametres(),
                rs -> resultat.put(TypeOperation.valueOf(rs.getString("type")), rs.getInt("nb")));
        return resultat;
    }

    @Override
    public Map<TypeOperation, BigDecimal> sommeParType() throws SQLException {
        Map<TypeOperation, BigDecimal> resultat = new EnumMap<>(TypeOperation.class);
        for (TypeOperation t : TypeOperation.values()) {
            resultat.put(t, BigDecimal.ZERO);
        }
        executerRequete("SELECT type, SUM(montant) AS total FROM operation GROUP BY type", parametres(),
                rs -> resultat.put(TypeOperation.valueOf(rs.getString("type")), rs.getBigDecimal("total")));
        return resultat;
    }

    /** Convertit la ligne courante en objet Operation. */
    private Operation lire(ResultSet rs) throws SQLException {
        Operation op = new Operation(TypeOperation.valueOf(rs.getString("type")), rs.getBigDecimal("montant"),
                rs.getObject("date_operation", LocalDateTime.class), rs.getInt("id_compte_source"),
                lireEntierNullable(rs, "id_compte_destination"), rs.getString("libelle"));
        op.setId(rs.getInt("id"));
        op.setNumeroCompteSource(rs.getString("numero_source"));
        op.setNumeroCompteDestination(rs.getString("numero_destination"));
        return op;
    }
}
