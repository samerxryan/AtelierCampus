package com.ateliercampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Atelier de cybersécurité proposé par AtelierCampus.
 *
 * <p>La capacité est strictement positive. Les informations animateur, salle
 * et niveau, héritées de la Partie 1, sont conservées afin de ne pas appauvrir
 * le catalogue existant.</p>
 */
@Entity
@Table(name = "ateliers")
public class Atelier implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final DateTimeFormatter FORMAT_FR =
            DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH'h'mm", Locale.FRENCH);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 180)
    @Column(nullable = false, length = 180)
    private String titre;

    @NotBlank
    @Size(max = 4000)
    @Column(nullable = false, length = 4000)
    private String description;

    @NotNull
    @Column(name = "date_heure", nullable = false)
    private LocalDateTime dateHeure;

    @Min(1)
    @Column(nullable = false)
    private int capacite;

    @Size(max = 200)
    @Column(length = 200)
    private String animateur;

    @Size(max = 100)
    @Column(length = 100)
    private String salle;

    @Size(max = 50)
    @Column(length = 50)
    private String niveau;

    /**
     * Côté inverse de la relation Inscription -> Atelier.
     * La colonne de jointure atelier_id appartient à Inscription (côté propriétaire).
     */
    @OneToMany(mappedBy = "atelier", fetch = FetchType.LAZY)
    private List<Inscription> inscriptions = new ArrayList<>();

    public Atelier() {
    }

    public Atelier(Long id, String titre, String description, LocalDateTime dateHeure,
                   int capacite, String animateur, String salle, String niveau) {
        setCapacite(capacite);
        this.id = id;
        this.titre = titre;
        this.description = description;
        this.dateHeure = dateHeure;
        this.animateur = animateur;
        this.salle = salle;
        this.niveau = niveau;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getDateHeure() {
        return dateHeure;
    }

    public void setDateHeure(LocalDateTime dateHeure) {
        this.dateHeure = dateHeure;
    }

    public int getCapacite() {
        return capacite;
    }

    public void setCapacite(int capacite) {
        if (capacite <= 0) {
            throw new IllegalArgumentException("La capacité d'un atelier doit être strictement positive.");
        }
        this.capacite = capacite;
    }

    public String getAnimateur() {
        return animateur;
    }

    public void setAnimateur(String animateur) {
        this.animateur = animateur;
    }

    public String getSalle() {
        return salle;
    }

    public void setSalle(String salle) {
        this.salle = salle;
    }

    public String getNiveau() {
        return niveau;
    }

    public void setNiveau(String niveau) {
        this.niveau = niveau;
    }

    public List<Inscription> getInscriptions() {
        return inscriptions;
    }

    public void setInscriptions(List<Inscription> inscriptions) {
        this.inscriptions = inscriptions;
    }

    /** Indique si l'atelier a déjà commencé. */
    public boolean isCommence() {
        return dateHeure != null && !dateHeure.isAfter(LocalDateTime.now());
    }

    public String getDateHeureFormatee() {
        if (dateHeure == null) {
            return "";
        }
        String valeur = dateHeure.format(FORMAT_FR);
        return Character.toUpperCase(valeur.charAt(0)) + valeur.substring(1);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Atelier other)) {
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
        return "Atelier{id=" + id + ", titre='" + titre + "', dateHeure=" + dateHeure
                + ", capacite=" + capacite + '}';
    }
}
