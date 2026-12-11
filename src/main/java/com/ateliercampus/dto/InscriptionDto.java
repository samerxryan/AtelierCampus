package com.ateliercampus.dto;

import com.ateliercampus.entity.Inscription;
import java.time.LocalDateTime;

/**
 * Vue REST d'une inscription. Le mot de passe de l'étudiant n'est jamais
 * présent dans ce DTO.
 */
public record InscriptionDto(
        Long id,
        Long etudiantId,
        String etudiantNom,
        String etudiantEmail,
        Long atelierId,
        String atelierTitre,
        LocalDateTime dateAtelier,
        LocalDateTime dateInscription,
        String statut
) {
    public static InscriptionDto from(Inscription inscription) {
        return new InscriptionDto(
                inscription.getId(),
                inscription.getEtudiant().getId(),
                inscription.getEtudiant().getNom(),
                inscription.getEtudiant().getEmail(),
                inscription.getAtelier().getId(),
                inscription.getAtelier().getTitre(),
                inscription.getAtelier().getDateHeure(),
                inscription.getDateInscription(),
                inscription.getStatut().name()
        );
    }
}
