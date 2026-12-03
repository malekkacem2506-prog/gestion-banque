package com.banque.modele;

/**
 * Un compte de connexion à l'application (table utilisateur).
 * Le mot de passe n'est jamais conservé : seulement son hash BCrypt.
 */
public class Utilisateur {

    private int id;
    private String login;
    private String motDePasseHash;
    private Role role;
    /** null pour un administrateur, identifiant de la fiche client pour un client. */
    private Integer idClient;

    public Utilisateur() {
    }

    public Utilisateur(String login, String motDePasseHash, Role role, Integer idClient) {
        this.login = login;
        this.motDePasseHash = motDePasseHash;
        this.role = role;
        this.idClient = idClient;
    }

    public boolean estAdmin() {
        return role == Role.ADMIN;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public void setMotDePasseHash(String motDePasseHash) {
        this.motDePasseHash = motDePasseHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Integer getIdClient() {
        return idClient;
    }

    public void setIdClient(Integer idClient) {
        this.idClient = idClient;
    }

    @Override
    public String toString() {
        return login + " (" + role + ")";
    }
}
