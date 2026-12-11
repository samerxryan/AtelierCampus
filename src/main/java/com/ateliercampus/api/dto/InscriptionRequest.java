package com.ateliercampus.api.dto;

import jakarta.validation.constraints.NotNull;

public record InscriptionRequest(@NotNull Long atelierId) { }
