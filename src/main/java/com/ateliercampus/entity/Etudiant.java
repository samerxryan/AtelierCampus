package com.ateliercampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Étudiant ou gestionnaire de la plateforme.
 *
 * <p>Le couple (nom, email) répond au modèle minimal demandé : le nom est
 * obligatoire et l'email est valide et unique. Le mot de passe n'est jamais
 * exposé par l'API : il est stocké sous forme de condensat BCrypt et les
 * réponses utilisent exclusivement des DTO.</p>
 */
@Entity
@Table(
        name = "etudiants",
        uniqueConstraints = @UniqueConstraint(name = "uk_etudiant_email", columnNames = "email")
)
public class Etudiant implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String nom;

    @NotBlank
    @Email
    @Size(max = 150)
    @Column(nullable = false, length = 150, unique = true)
    private String email;

    /** Condensat BCrypt uniquement ; jamais renvoyé par les contrôleurs REST. */
    @NotBlank
    @Column(name = "mot_de_passe", nullable = false, length = 100)
    private String motDePasse;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.ETUDIANT;

    /**
     * Côté inverse de la relation Inscription -> Etudiant.
     * La clé étrangère et la contrainte d'unicité vivent dans la table inscriptions.
     */
    @OneToMany(mappedBy = "etudiant", fetch = FetchType.LAZY)
    private List<Inscription> inscriptions = new ArrayList<>();

    public Etudiant() {
    }

    public Etudiant(String nom, String email, String motDePasse, Role role) {
        this.nom = nom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.role = role;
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

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public List<Inscription> getInscriptions() {
        return inscriptions;
    }

    public void setInscriptions(List<Inscription> inscriptions) {
        this.inscriptions = inscriptions;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Etudiant other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    /** Le mot de passe est volontairement absent du toString. */
    @Override
    public String toString() {
        return "Etudiant{id=" + id + ", nom='" + nom + "', email='" + email + "', role=" + role + '}';
    }
}
