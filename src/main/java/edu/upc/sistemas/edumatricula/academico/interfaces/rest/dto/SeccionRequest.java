package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SeccionRequest(
        @NotNull Long periodoId,
        @NotNull Long cursoId,
        @NotNull Long docenteId,
        @NotBlank String codigo,
        @NotNull @Min(value = 1, message = "Las vacantes deben ser mayores que 0") Integer vacantes,
        String aula,
        @NotEmpty(message = "La sección necesita al menos un bloque horario") List<@Valid BloqueHorarioDTO> horarios
) {}
