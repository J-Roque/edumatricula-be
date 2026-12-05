package edu.upc.sistemas.edumatricula.iam.api.dto;

import edu.upc.sistemas.edumatricula.iam.modelo.Rol;
import edu.upc.sistemas.edumatricula.iam.servicio.SesionIniciada;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Sesión iniciada")
public record LoginResponse(

		@Schema(description = "Token JWT. Se envía en la cabecera Authorization: Bearer {token}")
		String token,

		@Schema(description = "Rol del usuario; el frontend lo usa para mostrar su menú", example = "SECRETARIA")
		Rol rol) {

	public static LoginResponse desde(SesionIniciada sesion) {
		return new LoginResponse(sesion.token(), sesion.rol());
	}

}
