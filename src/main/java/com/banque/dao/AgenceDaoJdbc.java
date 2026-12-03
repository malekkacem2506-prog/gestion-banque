package com.banque.dao;

import com.banque.modele.Agence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Implémentation JDBC de {@link AgenceDao}. */
public class AgenceDaoJdbc extends DaoJdbcBase implements AgenceDao {

    private static final String SQL_INSERER = "INSERT INTO agence (code, nom, ville) VALUES (?, ?, ?)";
    private static final String SQL_MODIFIER = "UPDATE agence SET code = ?, nom = ?, ville = ? WHERE id = ?";
    private static final String SQL_SUPPRIMER = "DELETE FROM agence WHERE id = ?";
    private static final String SQL_SELECT = "SELECT id, code, nom, ville FROM agence";

    @Override
    public int ajouter(Agence agence) throws SQLException {
        int id = executerInsertion(SQL_INSERER,
                parametres(agence.getCode(), agence.getNom(), agence.getVille()));
        agence.setId(id);
        return id;
    }

    @Override
    public boolean modifier(Agence agence) throws SQLException {
        return executerMiseAJour(SQL_MODIFIER,
                parametres(agence.getCode(), agence.getNom(), agence.getVille(), agence.getId())) == 1;
    }

    @Override
    public boolean supprimer(int id) throws SQLException {
        return executerMiseAJour(SQL_SUPPRIMER, parametres(id)) == 1;
    }

    @Override
    public Agence trouverParId(int id) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE id = ?", parametres(id), this::lire);
    }

    @Override
    public List<Agence> trouverTous() throws SQLException {
        return executerRequete(SQL_SELECT + " ORDER BY code", parametres(), this::lire);
    }

    @Override
    public Agence trouverParCode(String code) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE code = ?", parametres(code), this::lire);
    }

    @Override
    public int compter() throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM agence", parametres()).intValue();
    }

    /** Convertit la ligne courante du ResultSet en objet Agence. */
    private Agence lire(ResultSet rs) throws SQLException {
        return new Agence(rs.getInt("id"), rs.getString("code"), rs.getString("nom"), rs.getString("ville"));
    }
}
