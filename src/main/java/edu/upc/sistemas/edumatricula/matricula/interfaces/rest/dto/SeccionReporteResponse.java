package edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto;

import java.math.BigDecimal;

public record SeccionReporteResponse(
        Long seccionId,
        String seccionCodigo,
        Long cursoId,
        String cursoCodigo,
        String cursoNombre,
        Long docenteId,
        String docenteNombre,
        String aula,
        int vacantes,
        long matriculados,
        BigDecimal ocupacion
) {}
