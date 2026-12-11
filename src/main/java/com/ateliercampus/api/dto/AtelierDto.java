package com.ateliercampus.api.dto;

import com.ateliercampus.model.Atelier;
import java.time.LocalDateTime;

public record AtelierDto(Long id, String titre, String description, LocalDateTime dateHeure,
                         int capacite, long inscriptionsConfirmees, long placesDisponibles,
                         boolean commence) {
    public static AtelierDto from(Atelier a, long confirmed) {
        return new AtelierDto(a.getId(), a.getTitre(), a.getDescription(), a.getDateHeure(), a.getCapacite(),
                confirmed, Math.max(0, a.getCapacite() - confirmed), !a.getDateHeure().isAfter(LocalDateTime.now()));
    }
}
