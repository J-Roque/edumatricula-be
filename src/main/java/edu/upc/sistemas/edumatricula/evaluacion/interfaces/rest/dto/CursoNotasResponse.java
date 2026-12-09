package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import edu.upc.sistemas.edumatricula.evaluacion.dominio.CondicionAcademica;

import java.math.BigDecimal;
import java.util.List;

public record CursoNotasResponse(
        Long matriculaId,
        String codigoCurso,
        String nombreCurso,
        Integer creditos,
        String seccion,
        List<NotaEvaluacionDTO> evaluaciones,
        BigDecimal promedioPonderado,
        Integer promedio,
        CondicionAcademica condicion
) {}