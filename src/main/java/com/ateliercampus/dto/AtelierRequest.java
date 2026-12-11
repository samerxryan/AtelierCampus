package com.ateliercampus.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * Corps de création / modification d'un atelier. Les contraintes Bean
 * Validation sont appliquées côté serveur avant l'appel au service.
 */
public record AtelierRequest(
        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 180, message = "Le titre ne doit pas dépasser 180 caractères")
        String titre,

        @NotBlank(message = "La description est obligatoire")
        @Size(max = 4000, message = "La description ne doit pas dépasser 4000 caractères")
        String description,

        @NotNull(message = "La date et l'heure sont obligatoires")
        @Future(message = "Un atelier doit être planifié dans le futur")
        LocalDateTime dateHeure,

        @Min(value = 1, message = "La capacité doit être strictement positive")
        @Max(value = 10000, message = "La capacité maximale est de 10000 places")
        int capacite,

        @Size(max = 200) String animateur,
        @Size(max = 100) String salle,
        @Size(max = 50) String niveau
) {
}
