package edu.upc.sistemas.edumatricula.config.seguridad;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

/**
 * Firma y verificación de los tokens JWT con una clave secreta (algoritmo HS256).
 */
@Configuration
public class JwtConfig {

	/** Nombre del dato del token que guarda el rol del usuario. */
	public static final String CLAIM_ROL = "rol";

	private static final int LONGITUD_MINIMA_SECRETO = 32;

	private final SecretKey clave;

	public JwtConfig(SeguridadProperties propiedades) {
		this.clave = crearClave(propiedades.jwtSecreto());
	}

	@Bean
	JwtEncoder jwtEncoder() {
		return new NimbusJwtEncoder(new ImmutableSecret<>(clave));
	}

	@Bean
	JwtDecoder jwtDecoder() {
		return NimbusJwtDecoder.withSecretKey(clave)
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
	}

	/**
	 * Convierte el dato "rol" del token en el permiso ROLE_xxx que usa Spring Security
	 * (por ejemplo, rol SECRETARIA → ROLE_SECRETARIA).
	 */
	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter permisos = new JwtGrantedAuthoritiesConverter();
		permisos.setAuthoritiesClaimName(CLAIM_ROL);
		permisos.setAuthorityPrefix("ROLE_");

		JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
		convertidor.setJwtGrantedAuthoritiesConverter(permisos);
		return convertidor;
	}

	private static SecretKey crearClave(String secreto) {
		if (secreto == null || secreto.length() < LONGITUD_MINIMA_SECRETO) {
			throw new IllegalStateException(
					"edumatricula.seguridad.jwt-secreto debe tener al menos " + LONGITUD_MINIMA_SECRETO + " caracteres.");
		}
		return new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

}
