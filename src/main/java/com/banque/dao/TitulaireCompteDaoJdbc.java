package com.banque.dao;

import com.banque.modele.Client;
import com.banque.modele.TitulaireCompte;

import java.sql.SQLException;
import java.util.List;

/** Implémentation JDBC de {@link TitulaireCompteDao}. */
public class TitulaireCompteDaoJdbc extends DaoJdbcBase implements TitulaireCompteDao {

    @Override
    public void ajouter(TitulaireCompte lien) throws SQLException {
        executerMiseAJour("INSERT INTO titulaire_compte (id_client, id_compte) VALUES (?, ?)",
                parametres(lien.getIdClient(), lien.getIdCompte()));
    }

    @Override
    public boolean supprimer(int idClient, int idCompte) throws SQLException {
        return executerMiseAJour("DELETE FROM titulaire_compte WHERE id_client = ? AND id_compte = ?",
                parametres(idClient, idCompte)) == 1;
    }

    @Override
    public List<TitulaireCompte> trouverTous() throws SQLException {
        return executerRequete("SELECT id_client, id_compte FROM titulaire_compte ORDER BY id_compte, id_client",
                parametres(), rs -> new TitulaireCompte(rs.getInt("id_client"), rs.getInt("id_compte")));
    }

    @Override
    public List<Client> trouverTitulaires(int idCompte) throws SQLException {
        String sql = ClientDaoJdbc.SQL_SELECT + " " + """
                 JOIN titulaire_compte t ON t.id_client = cl.id
                 WHERE t.id_compte = ?
                 ORDER BY cl.nom, cl.prenom""";
        return executerRequete(sql, parametres(idCompte), ClientDaoJdbc::lire);
    }

    @Override
    public boolean estTitulaire(int idClient, int idCompte) throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM titulaire_compte WHERE id_client = ? AND id_compte = ?",
                parametres(idClient, idCompte)).intValue() > 0;
    }

    @Override
    public int compterComptesDuClient(int idClient) throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM titulaire_compte WHERE id_client = ?",
                parametres(idClient)).intValue();
    }

    @Override
    public int compterTitulaires(int idCompte) throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM titulaire_compte WHERE id_compte = ?",
                parametres(idCompte)).intValue();
    }
}
