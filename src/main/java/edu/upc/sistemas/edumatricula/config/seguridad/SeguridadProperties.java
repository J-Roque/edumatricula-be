package edu.upc.sistemas.edumatricula.config.seguridad;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Valores de seguridad que se leen de application.properties (prefijo "edumatricula.seguridad").
 *
 * @param jwtSecreto            clave para firmar los tokens; mínimo 32 caracteres
 * @param jwtExpiracionMinutos  minutos que dura un token desde que se emite
 * @param origenesPermitidos    direcciones del frontend que pueden llamar a la API (CORS)
 */
@ConfigurationProperties(prefix = "edumatricula.seguridad")
public record SeguridadProperties(
		String jwtSecreto,
		long jwtExpiracionMinutos,
		List<String> origenesPermitidos
) {
}
