package com.ateliercampus.dto;

import com.ateliercampus.entity.Atelier;
import java.time.LocalDateTime;

/**
 * Vue REST d'un atelier. Aucune entité JPA n'est exposée directement, ce qui
 * évite les boucles de sérialisation et la fuite de données internes.
 */
public record AtelierDto(
        Long id,
        String titre,
        String description,
        String animateur,
        String salle,
        String niveau,
        LocalDateTime dateHeure,
        int capacite,
        long inscriptionsConfirmees,
        long placesDisponibles,
        boolean complet,
        boolean commence
) {
    public static AtelierDto from(Atelier atelier, long inscriptionsConfirmees) {
        long places = Math.max(0, atelier.getCapacite() - inscriptionsConfirmees);
        boolean commence = !atelier.getDateHeure().isAfter(LocalDateTime.now());
        return new AtelierDto(
                atelier.getId(),
                atelier.getTitre(),
                atelier.getDescription(),
                atelier.getAnimateur(),
                atelier.getSalle(),
                atelier.getNiveau(),
                atelier.getDateHeure(),
                atelier.getCapacite(),
                inscriptionsConfirmees,
                places,
                inscriptionsConfirmees >= atelier.getCapacite(),
                commence
        );
    }
}
