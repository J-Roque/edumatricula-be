package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CursoRequest(
        @NotBlank String codigo,
        @NotBlank String nombre,
        @NotNull @Min(value = 1, message = "Los créditos deben ser mayores que 0") Integer creditos
) {}