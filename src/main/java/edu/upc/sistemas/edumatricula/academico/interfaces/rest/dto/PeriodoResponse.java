package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;

import java.time.LocalDate;

public record PeriodoResponse(
        Long id,
        String codigo,
        LocalDate inicioMatricula,
        LocalDate finMatricula,
        LocalDate finRetiro,
        Integer maxCreditos,
        EstadoPeriodo estado
) {}
