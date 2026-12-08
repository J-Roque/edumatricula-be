package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record DocenteRequest(
        @NotBlank String nombres,
        @NotBlank String apellidos,
        @NotBlank String especialidad,
        @NotBlank @Email String correo,
        @NotBlank String telefono,
        @NotBlank @Email String correo_per,
        String passwordInicial
) {}
