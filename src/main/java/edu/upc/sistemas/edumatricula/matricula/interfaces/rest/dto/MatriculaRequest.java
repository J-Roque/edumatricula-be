package edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record MatriculaRequest(
        @NotEmpty(message = "Elige al menos una sección") List<@NotNull Long> seccionIds
) {}
