package com.banque.modele;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/** Un client de la banque, personne physique (table client). */
public class Client {

    private int id;
    private String cin;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String adresse;
    private LocalDate dateNaissance;
    private LocalDateTime dateCreation;

    public Client() {
    }

    public Client(String cin, String nom, String prenom, String email, String telephone,
                  String adresse, LocalDate dateNaissance) {
        this.cin = cin;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.telephone = telephone;
        this.adresse = adresse;
        this.dateNaissance = dateNaissance;
    }

    /** Prénom suivi du nom, ex. « Amine Ben Salah ». */
    public String getNomComplet() {
        return prenom + " " + nom;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCin() {
        return cin;
    }

    public void setCin(String cin) {
        this.cin = cin;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    @Override
    public String toString() {
        return getNomComplet() + " (CIN " + cin + ")";
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Client autre && autre.id == id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
