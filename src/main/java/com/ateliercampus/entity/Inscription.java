package com.ateliercampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Inscription d'un étudiant à un atelier.
 *
 * <p><strong>Côté propriétaire :</strong> cette entité porte les deux clés
 * étrangères et la contrainte d'unicité (etudiant_id, atelier_id). Les
 * relations @ManyToOne sont donc déclarées ici, avec optional=false. Les
 * collections @OneToMany de Etudiant et Atelier sont les côtés inverses
 * (mappedBy) et ne possèdent pas de colonne de jointure supplémentaire.</p>
 */
@Entity
@Table(
        name = "inscriptions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_inscription_etudiant_atelier",
                columnNames = {"etudiant_id", "atelier_id"}
        ),
        indexes = @Index(name = "ix_inscription_atelier_statut", columnList = "atelier_id,statut")
)
public class Inscription implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Statut {
        CONFIRMEE,
        ANNULEE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atelier_id", nullable = false)
    private Atelier atelier;

    @NotNull
    @Column(name = "date_inscription", nullable = false)
    private LocalDateTime dateInscription;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut = Statut.CONFIRMEE;

    public Inscription() {
    }

    public Inscription(Etudiant etudiant, Atelier atelier, LocalDateTime dateInscription, Statut statut) {
        this.etudiant = etudiant;
        this.atelier = atelier;
        this.dateInscription = dateInscription;
        this.statut = statut;
    }

    @PrePersist
    void initialiser() {
        if (dateInscription == null) {
            dateInscription = LocalDateTime.now();
        }
        if (statut == null) {
            statut = Statut.CONFIRMEE;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public Atelier getAtelier() {
        return atelier;
    }

    public void setAtelier(Atelier atelier) {
        this.atelier = atelier;
    }

    public LocalDateTime getDateInscription() {
        return dateInscription;
    }

    public void setDateInscription(LocalDateTime dateInscription) {
        this.dateInscription = dateInscription;
    }

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public boolean isConfirmee() {
        return Statut.CONFIRMEE == statut;
    }

    public boolean isAnnulee() {
        return Statut.ANNULEE == statut;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Inscription other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Inscription{id=" + id + ", statut=" + statut
                + ", etudiant=" + (etudiant != null ? etudiant.getEmail() : null)
                + ", atelier=" + (atelier != null ? atelier.getId() : null) + '}';
    }
}
