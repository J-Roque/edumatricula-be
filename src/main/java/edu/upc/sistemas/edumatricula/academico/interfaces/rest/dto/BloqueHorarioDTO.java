package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import edu.upc.sistemas.edumatricula.academico.dominio.DiaSemana;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record BloqueHorarioDTO(
        @NotNull DiaSemana diaSemana,
        @NotNull LocalTime horaInicio,
        @NotNull LocalTime horaFin
) {}
