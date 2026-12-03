package com.banque.modele;

import java.util.Objects;

/** Une agence bancaire (table agence). */
public class Agence {

    private int id;
    private String code;
    private String nom;
    private String ville;

    public Agence() {
    }

    public Agence(int id, String code, String nom, String ville) {
        this.id = id;
        this.code = code;
        this.nom = nom;
        this.ville = ville;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    /** Texte affiché dans les listes déroulantes. */
    @Override
    public String toString() {
        return code + " — " + nom;
    }

    /** Deux agences sont égales si elles ont le même identifiant (utile pour les JComboBox). */
    @Override
    public boolean equals(Object o) {
        return o instanceof Agence autre && autre.id == id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
