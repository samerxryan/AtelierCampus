package com.ateliercampus.dto;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Format d'erreur uniforme. Aucune trace applicative ni donnée sensible
 * n'est renvoyée au client.
 */
public record ErreurApi(
        String horodatage,
        int status,
        String erreur,
        String message,
        String chemin,
        Map<String, String> details
) {
    public static ErreurApi of(int status, String erreur, String message, String chemin) {
        return new ErreurApi(OffsetDateTime.now().toString(), status, erreur, message, chemin, null);
    }

    public static ErreurApi of(int status, String erreur, String message, String chemin,
                               Map<String, String> details) {
        return new ErreurApi(OffsetDateTime.now().toString(), status, erreur, message, chemin, details);
    }
}
