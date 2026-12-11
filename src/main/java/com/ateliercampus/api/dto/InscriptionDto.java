package com.ateliercampus.api.dto;

import com.ateliercampus.model.Inscription;
import java.time.LocalDateTime;

public record InscriptionDto(Long id, Long etudiantId, String etudiantNom, Long atelierId,
                             String atelierTitre, LocalDateTime dateInscription, String statut) {
    public static InscriptionDto from(Inscription i) {
        return new InscriptionDto(i.getId(), i.getEtudiant().getId(), i.getEtudiant().getNom(),
                i.getAtelier().getId(), i.getAtelier().getTitre(), i.getDateInscription(), i.getStatut().name());
    }
}
