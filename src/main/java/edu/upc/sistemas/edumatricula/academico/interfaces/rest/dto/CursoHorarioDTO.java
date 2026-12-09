package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import java.util.List;

public record CursoHorarioDTO(
        String codigoCurso,
        String nombreCurso,
        Integer creditos,
        String seccion,
        String aula,
        String docente,
        List<BloqueHorarioDTO> horarios
) {}