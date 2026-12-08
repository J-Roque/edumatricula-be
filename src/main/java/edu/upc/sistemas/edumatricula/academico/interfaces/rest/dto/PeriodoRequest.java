package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record PeriodoRequest(
        @NotBlank String codigo,
        @NotNull LocalDate inicioMatricula,
        @NotNull LocalDate finMatricula,
        @NotNull LocalDate finRetiro,
        @NotNull @Min(value = 1, message = "El límite de créditos debe ser mayor que 0") Integer maxCreditos
) {}
