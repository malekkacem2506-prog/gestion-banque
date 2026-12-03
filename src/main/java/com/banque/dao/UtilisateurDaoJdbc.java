package com.banque.dao;

import com.banque.modele.Role;
import com.banque.modele.Utilisateur;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Implémentation JDBC de {@link UtilisateurDao}. */
public class UtilisateurDaoJdbc extends DaoJdbcBase implements UtilisateurDao {

    private static final String SQL_INSERER =
            "INSERT INTO utilisateur (login, mot_de_passe_hash, role, id_client) VALUES (?, ?, ?, ?)";
    /** Le hash n'est pas modifié ici : voir modifierMotDePasse(). */
    private static final String SQL_MODIFIER = "UPDATE utilisateur SET login = ?, role = ?, id_client = ? WHERE id = ?";
    private static final String SQL_SUPPRIMER = "DELETE FROM utilisateur WHERE id = ?";
    private static final String SQL_SELECT = "SELECT id, login, mot_de_passe_hash, role, id_client FROM utilisateur";

    @Override
    public int ajouter(Utilisateur u) throws SQLException {
        int id = executerInsertion(SQL_INSERER,
                parametres(u.getLogin(), u.getMotDePasseHash(), u.getRole(), u.getIdClient()));
        u.setId(id);
        return id;
    }

    @Override
    public boolean modifier(Utilisateur u) throws SQLException {
        return executerMiseAJour(SQL_MODIFIER,
                parametres(u.getLogin(), u.getRole(), u.getIdClient(), u.getId())) == 1;
    }

    @Override
    public boolean supprimer(int id) throws SQLException {
        return executerMiseAJour(SQL_SUPPRIMER, parametres(id)) == 1;
    }

    @Override
    public Utilisateur trouverParId(int id) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE id = ?", parametres(id), this::lire);
    }

    @Override
    public List<Utilisateur> trouverTous() throws SQLException {
        return executerRequete(SQL_SELECT + " ORDER BY role, login", parametres(), this::lire);
    }

    @Override
    public Utilisateur trouverParLogin(String login) throws SQLException {
        // Requête préparée : si login = "' OR 1=1 --", MySQL cherche un utilisateur
        // dont le login est EXACTEMENT ce texte. Il n'en trouve aucun.
        return executerRequeteUnique(SQL_SELECT + " WHERE login = ?", parametres(login), this::lire);
    }

    @Override
    public Utilisateur trouverParClient(int idClient) throws SQLException {
        return executerRequeteUnique(SQL_SELECT + " WHERE id_client = ?", parametres(idClient), this::lire);
    }

    @Override
    public boolean modifierMotDePasse(int idUtilisateur, String nouveauHash) throws SQLException {
        return executerMiseAJour("UPDATE utilisateur SET mot_de_passe_hash = ? WHERE id = ?",
                parametres(nouveauHash, idUtilisateur)) == 1;
    }

    @Override
    public int compterAdministrateurs() throws SQLException {
        return executerCalcul("SELECT COUNT(*) FROM utilisateur WHERE role = 'ADMIN'", parametres()).intValue();
    }

    private Utilisateur lire(ResultSet rs) throws SQLException {
        Utilisateur u = new Utilisateur(rs.getString("login"), rs.getString("mot_de_passe_hash"),
                Role.valueOf(rs.getString("role")), lireEntierNullable(rs, "id_client"));
        u.setId(rs.getInt("id"));
        return u;
    }
}
