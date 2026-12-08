package edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto;

import jakarta.validation.constraints.NotNull;

public record CambiarEstadoRequest(
        @NotNull Boolean activo
) {}