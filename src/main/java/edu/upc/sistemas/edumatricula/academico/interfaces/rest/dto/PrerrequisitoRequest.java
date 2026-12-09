package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import jakarta.validation.constraints.NotNull;

public record PrerrequisitoRequest(
        @NotNull Long prerrequisitoId
) {}