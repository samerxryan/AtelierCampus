package com.ateliercampus.model;

import java.io.Serializable;
import java.util.Objects;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/**
 * Modèle représentant un étudiant inscrit ou candidat aux ateliers.
 * Conforme au modèle minimal commun : id, nom non vide, email valide et unique.
 */
@Entity
@Table(name = "etudiants", uniqueConstraints = @UniqueConstraint(name = "uk_etudiant_email", columnNames = "email"))
public class Etudiant implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Size(max = 100)
    private String nom;
    @NotBlank @Email @Size(max = 120) @Column(nullable = false, length = 120)
    private String email;
    @Column(name = "mot_de_passe", nullable = false, length = 60)
    private String motDePasse;
    @NotBlank @Column(nullable = false, length = 20)
    private String role;

    @OneToMany(mappedBy = "etudiant", fetch = FetchType.LAZY)
    private java.util.List<Inscription> inscriptions = new java.util.ArrayList<>();

    public Etudiant() {
    }

    public Etudiant(Long id, String nom, String email) {
        this.id = id;
        this.nom = nom;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Etudiant etudiant = (Etudiant) o;
        return Objects.equals(id, etudiant.id) || Objects.equals(email, etudiant.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }

    @Override
    public String toString() {
        return "Etudiant{" +
                "id=" + id +
                ", nom='" + nom + '\'' +
                ", email='" + email + '\'' +
                '}';
    }
}

