package com.banque.dao;

import com.banque.modele.Compte;
import com.banque.modele.StatutCompte;
import com.banque.modele.TypeCompte;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Implémentation JDBC de {@link CompteDao}. */
public class CompteDaoJdbc extends DaoJdbcBase implements CompteDao {

    private static final String SQL_INSERER = """
            INSERT INTO compte (numero, type, solde, decouvert_autorise, taux_interet, statut,
                                date_ouverture, id_agence)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)""";
    /** Le solde n'est volontairement PAS modifiable ici : il ne change que par des opérations. */
    private static final String SQL_MODIFIER = """
            UPDATE compte SET numero = ?, type = ?, decouvert_autorise = ?, taux_interet = ?,
                              statut = ?, id_agence = ?
            WHERE id = ?""";
    private static final String SQL_SUPPRIMER = "DELETE FROM compte WHERE id = ?";

    /**
     * Sélection commune : jointure avec agence pour le code, et sous-requête GROUP_CONCAT
     * qui rassemble les noms des titulaires en une seule chaîne (« Amine Ben Salah, Leila Hammami »).
     */
    private static final String SQL_SELECT = """
            SELECT c.id, c.numero, c.type, c.solde, c.decouvert_autorise, c.taux_interet, c.statut,
                   c.date_ouverture, c.id_agence, a.code AS code_agence,
                   (SELECT GROUP_CONCAT(CONCAT(cl.prenom, ' ', cl.nom) ORDER BY cl.nom SEPARATOR ', ')
                      FROM titulaire_compte t JOIN client cl ON cl.id = t.id_client
                     WHERE t.id_compte = c.id) AS titulaires
            FROM compte c
            JOIN agence a ON a.id = c.id_agence""";

    @Override
    public int ajouter(Compte c) throws SQLException {
        int id = executerInsertion(SQL_INSERER, parametres(c.getNumero(), c.getType(), c.getSolde(),
                c.getDecouvertAutorise(), c.getTauxInteret(), c.getStatut(),
                c.getDateOuverture() != null ? c.getDateOuverture() : LocalDate.now(), c.getIdAgence()));
        c.setId(id);
        return id;
    }

    @Override
    public boolean modifier(Compte c) throws SQLException {
        return executerMiseAJour(SQL_MODIFIER, parametres(c.getNumero(), c.getType(),
                c.getDecouvertAutorise(), c.getTauxInteret(), c.getStatut(), c.getIdAgence(), c.getId())) == 1;
    }

    @Override
    public boolean supprimer(int id) throws SQLException {
        return executerMiseAJour(SQL_SUPPRIMER, parametres(id)) == 1;
    }

    @Override
    public Compte trouverParId(int id) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE c.id = ?", parametres(id), this::lire);
    }

    @Override
    public List<Compte> trouverTous() throws SQLException {
        return executerRequete(SQL_SELECT + " ORDER BY c.numero", parametres(), this::lire);
    }

    @Override
    public Compte trouverParNumero(String numero) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE c.numero = ?", parametres(numero), this::lire);
    }

    @Override
    public List<Compte> trouverParClient(int idClient) throws SQLException {
        String sql = SQL_SELECT + " " + """
                 WHERE c.id IN (SELECT id_compte FROM titulaire_compte WHERE id_client = ?)
                 ORDER BY c.numero""";
        return executerRequete(sql, parametres(idClient), this::lire);
    }

    @Override
    public List<Compte> filtrer(TypeCompte type, StatutCompte statut, Integer idAgence) throws SQLException {
        // La requête est construite morceau par morceau, mais les VALEURS restent des « ? » :
        // seul du texte SQL écrit par nous est concaténé, jamais une saisie de l'utilisateur.
        StringBuilder sql = new StringBuilder(SQL_SELECT).append(" WHERE 1 = 1");
        List<Object> params = parametres();
        if (type != null) {
            sql.append(" AND c.type = ?");
            params.add(type);
        }
        if (statut != null) {
            sql.append(" AND c.statut = ?");
            params.add(statut);
        }
        if (idAgence != null) {
            sql.append(" AND c.id_agence = ?");
            params.add(idAgence);
        }
        sql.append(" ORDER BY c.numero");
        return executerRequete(sql.toString(), params, this::lire);
    }

    @Override
    public boolean modifierSolde(int idCompte, BigDecimal variation) throws SQLException {
        return executerMiseAJour("UPDATE compte SET solde = solde + ? WHERE id = ?",
                parametres(variation, idCompte)) == 1;
    }

    @Override
    public boolean modifierStatut(int idCompte, StatutCompte statut) throws SQLException {
        return executerMiseAJour("UPDATE compte SET statut = ? WHERE id = ?", parametres(statut, idCompte)) == 1;
    }

    @Override
    public int compterParAgence(int idAgence) throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM compte WHERE id_agence = ?", parametres(idAgence)).intValue();
    }

    @Override
    public int prochainIdentifiant() throws SQLException {
        return executerCalcul("SELECT COALESCE(MAX(id), 0) + 1 FROM compte", parametres()).intValue();
    }

    @Override
    public Map<StatutCompte, Integer> compterParStatut() throws SQLException {
        Map<StatutCompte, Integer> resultat = new EnumMap<>(StatutCompte.class);
        for (StatutCompte s : StatutCompte.values()) {
            resultat.put(s, 0);
        }
        executerRequete("SELECT statut, COUNT(*) AS nb FROM compte GROUP BY statut", parametres(),
                rs -> resultat.put(StatutCompte.valueOf(rs.getString("statut")), rs.getInt("nb")));
        return resultat;
    }

    @Override
    public Map<TypeCompte, BigDecimal> sommeSoldesParType() throws SQLException {
        Map<TypeCompte, BigDecimal> resultat = new EnumMap<>(TypeCompte.class);
        for (TypeCompte t : TypeCompte.values()) {
            resultat.put(t, BigDecimal.ZERO);
        }
        executerRequete("SELECT type, SUM(solde) AS total FROM compte GROUP BY type", parametres(),
                rs -> resultat.put(TypeCompte.valueOf(rs.getString("type")), rs.getBigDecimal("total")));
        return resultat;
    }

    /** Convertit la ligne courante en objet Compte. */
    private Compte lire(ResultSet rs) throws SQLException {
        Compte c = new Compte();
        c.setId(rs.getInt("id"));
        c.setNumero(rs.getString("numero"));
        c.setType(TypeCompte.valueOf(rs.getString("type")));
        c.setSolde(rs.getBigDecimal("solde"));
        c.setDecouvertAutorise(rs.getBigDecimal("decouvert_autorise"));
        c.setTauxInteret(rs.getBigDecimal("taux_interet"));
        c.setStatut(StatutCompte.valueOf(rs.getString("statut")));
        c.setDateOuverture(rs.getObject("date_ouverture", LocalDate.class));
        c.setIdAgence(rs.getInt("id_agence"));
        c.setCodeAgence(rs.getString("code_agence"));
        c.setTitulaires(rs.getString("titulaires"));
        return c;
    }
}
