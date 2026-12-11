package com.ateliercampus.api.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record AtelierRequest(
        @NotBlank @Size(max = 180) String titre,
        @NotBlank @Size(max = 4000) String description,
        @NotNull @Future LocalDateTime dateHeure,
        @Min(1) int capacite) { }
