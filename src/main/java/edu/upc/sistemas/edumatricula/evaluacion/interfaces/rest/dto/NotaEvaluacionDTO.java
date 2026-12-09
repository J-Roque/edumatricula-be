package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import java.math.BigDecimal;

public record NotaEvaluacionDTO (
        Long evaluacionId,
        String nombreEvaluacion,
        BigDecimal peso,
        BigDecimal valor
) {}