package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record EvaluacionRequest(

        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres") String nombre,

        @NotNull(message = "El peso es obligatorio") @DecimalMin(value = "0.01", message = "El peso debe ser mayor a cero") @DecimalMax(value = "100", message = "El peso no puede superar 100") @Digits(integer = 3, fraction = 2) BigDecimal peso

) {
}