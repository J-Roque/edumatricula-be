package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import java.math.BigDecimal;

public record EvaluacionResponse(
        Long id,
        String nombre,
        BigDecimal peso) {
}