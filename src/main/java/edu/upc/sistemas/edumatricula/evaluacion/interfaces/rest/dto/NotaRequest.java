package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record NotaRequest(

        @NotNull(message = "La matrícula es obligatoria") @Positive(message = "La matrícula debe ser válida") Long matriculaId,

        @NotNull(message = "La evaluación es obligatoria") @Positive(message = "La evaluación debe ser válida") Long evaluacionId,

        @NotNull(message = "La nota es obligatoria") @DecimalMin(value = "0", message = "La nota mínima es 0") @DecimalMax(value = "20", message = "La nota máxima es 20") @Digits(integer = 2, fraction = 2, message = "La nota admite hasta dos decimales") BigDecimal valor

) {
}