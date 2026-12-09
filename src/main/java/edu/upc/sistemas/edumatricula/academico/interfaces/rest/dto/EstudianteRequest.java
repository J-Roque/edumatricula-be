package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import jakarta.validation.constraints.*;

public record EstudianteRequest(
        @NotBlank String nombres,
        @NotBlank String apellidos,
        @NotBlank @Size(max = 8) String dni,
        @NotBlank @Email String correo,
        @NotBlank String carrera,
        String passwordInicial
) {}