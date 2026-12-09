package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RegistroEvaluacionesRequest(

        @NotEmpty(message = "Debe registrar al menos una evaluación") List<@NotNull @Valid EvaluacionRequest> evaluaciones

) {
}