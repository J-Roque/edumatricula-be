package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import java.util.List;

public record EstudianteNotasResponse(
        String codigoEstudiante,
        String nombreCompleto,
        String periodo,
        List<CursoNotasResponse> cursos
) {}
