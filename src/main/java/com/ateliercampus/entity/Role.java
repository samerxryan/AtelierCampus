package com.ateliercampus.entity;

/**
 * Rôles applicatifs. La valeur est stockée en base sous forme de chaîne
 * (ETUDIANT ou GESTIONNAIRE) grâce à @Enumerated(EnumType.STRING).
 */
public enum Role {
    ETUDIANT,
    GESTIONNAIRE
}
