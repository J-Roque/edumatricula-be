package edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Datos para iniciar sesión")
public record LoginRequest(

		@Schema(description = "Correo institucional", example = "secretaria@edumatricula.local")
		@NotBlank(message = "El correo es obligatorio")
		@Email(message = "El correo no tiene un formato válido")
		String correo,

		@Schema(description = "Contraseña", example = "Secretaria2026!")
		@NotBlank(message = "La contraseña es obligatoria")
		String contrasena) {
}
