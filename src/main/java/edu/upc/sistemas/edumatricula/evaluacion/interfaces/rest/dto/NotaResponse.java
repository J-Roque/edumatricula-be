package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import java.math.BigDecimal;

public record NotaResponse(
        Long id,
        Long matriculaId,
        Long evaluacionId,
        BigDecimal valor) {
}