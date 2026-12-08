package edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto;

import jakarta.validation.constraints.*;

public record EstudianteRequest(
        @NotBlank String nombres,
        @NotBlank String apellidos,
        @NotBlank @Size(max = 8) String dni,
        @NotBlank @Email String email,
        @NotBlank String carrera,
        @NotBlank String telefono,
        @NotBlank @Email String correo_per,
        String passwordInicial
) {}