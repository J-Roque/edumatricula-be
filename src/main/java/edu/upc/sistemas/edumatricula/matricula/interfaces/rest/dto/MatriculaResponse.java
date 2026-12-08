package edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto;

import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;

import java.time.LocalDateTime;

public record MatriculaResponse(
        Long id,
        Long seccionId,
        String seccionCodigo,
        String cursoCodigo,
        String cursoNombre,
        Integer creditos,
        LocalDateTime fecha,
        EstadoMatricula estado
) {}
