package edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto;

import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.BloqueHorarioDTO;

import java.util.List;

public record OfertaSeccionResponse(
        Long seccionId,
        String seccionCodigo,
        Long cursoId,
        String cursoCodigo,
        String cursoNombre,
        Integer creditos,
        String docenteNombre,
        String aula,
        Integer vacantes,
        Integer disponibles,
        List<String> prerrequisitos,
        List<BloqueHorarioDTO> horarios,
        boolean matriculado,
        Long matriculaId
) {}
