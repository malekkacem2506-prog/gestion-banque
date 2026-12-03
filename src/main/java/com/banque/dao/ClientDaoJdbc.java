package com.banque.dao;

import com.banque.modele.Client;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Implémentation JDBC de {@link ClientDao}. */
public class ClientDaoJdbc extends DaoJdbcBase implements ClientDao {

    private static final String SQL_INSERER = """
            INSERT INTO client (cin, nom, prenom, email, telephone, adresse, date_naissance)
            VALUES (?, ?, ?, ?, ?, ?, ?)""";
    private static final String SQL_MODIFIER = """
            UPDATE client SET cin = ?, nom = ?, prenom = ?, email = ?, telephone = ?, adresse = ?,
                              date_naissance = ?
            WHERE id = ?""";
    private static final String SQL_SUPPRIMER = "DELETE FROM client WHERE id = ?";
    static final String SQL_SELECT = """
            SELECT cl.id, cl.cin, cl.nom, cl.prenom, cl.email, cl.telephone, cl.adresse,
                   cl.date_naissance, cl.date_creation
            FROM client cl""";

    @Override
    public int ajouter(Client c) throws SQLException {
        int id = executerInsertion(SQL_INSERER, parametres(c.getCin(), c.getNom(), c.getPrenom(),
                c.getEmail(), c.getTelephone(), c.getAdresse(), c.getDateNaissance()));
        c.setId(id);
        return id;
    }

    @Override
    public boolean modifier(Client c) throws SQLException {
        return executerMiseAJour(SQL_MODIFIER, parametres(c.getCin(), c.getNom(), c.getPrenom(),
                c.getEmail(), c.getTelephone(), c.getAdresse(), c.getDateNaissance(), c.getId())) == 1;
    }

    @Override
    public boolean supprimer(int id) throws SQLException {
        return executerMiseAJour(SQL_SUPPRIMER, parametres(id)) == 1;
    }

    @Override
    public Client trouverParId(int id) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE cl.id = ?", parametres(id), ClientDaoJdbc::lire);
    }

    @Override
    public List<Client> trouverTous() throws SQLException {
        return executerRequete(SQL_SELECT + " ORDER BY cl.nom, cl.prenom", parametres(), ClientDaoJdbc::lire);
    }

    @Override
    public List<Client> rechercher(String motCle) throws SQLException {
        // Le mot-clé est un PARAMÈTRE : même « ' OR 1=1 -- » est cherché comme un simple texte.
        String motif = "%" + motCle.trim() + "%";
        String sql = SQL_SELECT + " " + """
                 WHERE cl.nom LIKE ? OR cl.prenom LIKE ? OR cl.cin LIKE ? OR cl.email LIKE ?
                    OR CONCAT(cl.prenom, ' ', cl.nom) LIKE ?
                 ORDER BY cl.nom, cl.prenom""";
        return executerRequete(sql, parametres(motif, motif, motif, motif, motif), ClientDaoJdbc::lire);
    }

    @Override
    public Client trouverParCin(String cin) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE cl.cin = ?", parametres(cin), ClientDaoJdbc::lire);
    }

    @Override
    public Client trouverParEmail(String email) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE cl.email = ?", parametres(email), ClientDaoJdbc::lire);
    }

    @Override
    public int compter() throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM client", parametres()).intValue();
    }

    /**
     * Convertit la ligne courante en objet Client.
     * Méthode statique réutilisée par TitulaireCompteDaoJdbc (liste des titulaires d'un compte).
     */
    static Client lire(ResultSet rs) throws SQLException {
        Client c = new Client(rs.getString("cin"), rs.getString("nom"), rs.getString("prenom"),
                rs.getString("email"), rs.getString("telephone"), rs.getString("adresse"),
                rs.getObject("date_naissance", LocalDate.class));
        c.setId(rs.getInt("id"));
        c.setDateCreation(rs.getObject("date_creation", LocalDateTime.class));
        return c;
    }
}
