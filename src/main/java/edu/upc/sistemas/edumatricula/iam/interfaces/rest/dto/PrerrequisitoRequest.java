package edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto;

import jakarta.validation.constraints.NotNull;

public record PrerrequisitoRequest(
        @NotNull Long prerrequisitoId
) {}