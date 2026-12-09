package edu.upc.sistemas.edumatricula.iam.aplicacion;

import edu.upc.sistemas.edumatricula.config.seguridad.JwtConfig;
import edu.upc.sistemas.edumatricula.config.seguridad.SeguridadProperties;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Genera el token JWT que el frontend envía en cada petición.
 * El token guarda el correo del usuario (subject), su rol y la fecha de vencimiento.
 */
@Service
public class TokenService {

	private static final String EMISOR = "edumatricula";

	private final JwtEncoder jwtEncoder;
	private final Duration duracion;

	public TokenService(JwtEncoder jwtEncoder, SeguridadProperties propiedades) {
		this.jwtEncoder = jwtEncoder;
		this.duracion = Duration.ofMinutes(propiedades.jwtExpiracionMinutos());
	}

	public String generarToken(Usuario usuario) {
		Instant ahora = Instant.now();

		JwtClaimsSet datos = JwtClaimsSet.builder()
				.issuer(EMISOR)
				.subject(usuario.getCorreo())
				.claim(JwtConfig.CLAIM_ROL, usuario.getRol().name())
				.issuedAt(ahora)
				.expiresAt(ahora.plus(duracion))
				.build();

		JwsHeader encabezado = JwsHeader.with(MacAlgorithm.HS256).build();

		return jwtEncoder.encode(JwtEncoderParameters.from(encabezado, datos)).getTokenValue();
	}

}
