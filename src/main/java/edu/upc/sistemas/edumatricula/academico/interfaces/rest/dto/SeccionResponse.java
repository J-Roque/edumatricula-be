package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import java.util.List;

public record SeccionResponse(
        Long id,
        String codigo,
        Long periodoId,
        String periodoCodigo,
        Long cursoId,
        String cursoCodigo,
        String cursoNombre,
        Integer creditos,
        Long docenteId,
        String docenteNombre,
        Integer vacantes,
        String aula,
        List<BloqueHorarioDTO> horarios
) {}
