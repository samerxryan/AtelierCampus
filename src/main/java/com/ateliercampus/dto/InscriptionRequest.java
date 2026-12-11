package com.ateliercampus.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Corps d'inscription. Il ne contient volontairement que l'identifiant de
 * l'atelier : l'identité de l'étudiant provient exclusivement de la session
 * authentifiée, jamais du client.
 */
public record InscriptionRequest(
        @NotNull(message = "L'identifiant de l'atelier est obligatoire")
        @Positive(message = "L'identifiant de l'atelier doit être positif")
        Long atelierId
) {
}
