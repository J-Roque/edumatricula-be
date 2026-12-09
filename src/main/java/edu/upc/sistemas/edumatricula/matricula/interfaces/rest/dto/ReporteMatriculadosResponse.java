package edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReporteMatriculadosResponse(
        Long periodoId,
        String periodoCodigo,
        List<SeccionReporteResponse> secciones,
        int totalVacantes,
        long totalMatriculados,
        BigDecimal ocupacion
) {}
