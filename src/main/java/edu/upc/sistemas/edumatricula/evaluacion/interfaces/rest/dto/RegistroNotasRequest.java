package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RegistroNotasRequest(

        @NotEmpty(message = "Debe enviar al menos una nota") List<@NotNull @Valid NotaRequest> notas

) {
}