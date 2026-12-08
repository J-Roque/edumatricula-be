package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import java.util.List;

public record CursoResponse(
        Long id,
        String codigo,
        String nombre,
        Integer creditos,
        Boolean activo,
        List<CursoDTO> prerrequisitos
) {}