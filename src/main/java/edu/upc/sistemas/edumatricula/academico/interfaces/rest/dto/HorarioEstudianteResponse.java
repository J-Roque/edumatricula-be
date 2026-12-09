package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import java.util.List;

public record HorarioEstudianteResponse(
        String codigoEstudiante,
        String nombreCompleto,
        String dni,
        String carrera,
        String periodo,
        int totalCreditos,
        List<CursoHorarioDTO> cursos
) {}