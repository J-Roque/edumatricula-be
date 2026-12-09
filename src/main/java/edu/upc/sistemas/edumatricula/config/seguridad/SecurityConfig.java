package edu.upc.sistemas.edumatricula.config.seguridad;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Reglas de seguridad de la API.
 * <ul>
 *   <li>Sin sesiones: cada petición se identifica con su token JWT (cabecera Authorization: Bearer ...).</li>
 *   <li>El login y la documentación de Swagger son públicos.</li>
 *   <li>Cada ruta solo la puede usar el rol indicado en la Tabla 8 del informe.</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

	private static final String ESTUDIANTE = "ESTUDIANTE";
	private static final String DOCENTE = "DOCENTE";
	private static final String SECRETARIA = "SECRETARIA";

	private static final String[] RUTAS_DOCUMENTACION = {
			"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
	};

	private final SeguridadProperties propiedades;
	private final ManejadorErroresSeguridad manejadorErrores;
	private final JwtAuthenticationConverter convertidorToken;

	public SecurityConfig(SeguridadProperties propiedades,
			ManejadorErroresSeguridad manejadorErrores,
			JwtAuthenticationConverter convertidorToken) {
		this.propiedades = propiedades;
		this.manejadorErrores = manejadorErrores;
		this.convertidorToken = convertidorToken;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(this::definirPermisosPorRuta)
				.oauth2ResourceServer(servidor -> servidor
						.jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorToken))
						.authenticationEntryPoint(manejadorErrores))
				.exceptionHandling(errores -> errores
						.authenticationEntryPoint(manejadorErrores)
						.accessDeniedHandler(manejadorErrores))
				.build();
	}

	/**
	 * Permisos por ruta según la Tabla 8 del informe. El orden importa: gana la primera regla que coincide,
	 * por eso las rutas más específicas van antes que las generales.
	 * Quien agregue un endpoint con un rol distinto debe agregar su regla aquí.
	 */
	private void definirPermisosPorRuta(
			AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry rutas) {
		rutas
				// Públicas
				.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
				.requestMatchers(RUTAS_DOCUMENTACION).permitAll()
				.requestMatchers("/error").permitAll()

				// Estudiante: sus datos, la oferta del periodo y su matrícula (HU05, HU06, HU07, HU10)
				.requestMatchers("/api/estudiantes/me/**").hasRole(ESTUDIANTE)
				.requestMatchers(HttpMethod.GET, "/api/periodos/vigente", "/api/periodos/*/oferta").hasRole(ESTUDIANTE)
				.requestMatchers("/api/matriculas/**").hasRole(ESTUDIANTE)

				// Docente: evaluaciones y notas de sus secciones (HU08, HU09)
				.requestMatchers("/api/secciones/*/evaluaciones", "/api/secciones/*/notas").hasRole(DOCENTE)
				.requestMatchers("/api/docentes/me/**").hasRole(DOCENTE)

				// Secretaría: mantenimientos y reportes (HU02, HU03, HU04, HU11, HU12)
				.requestMatchers(
						"/api/estudiantes/**", "/api/docentes/**", "/api/cursos/**",
						"/api/periodos/**", "/api/secciones/**", "/api/reportes/**")
				.hasRole(SECRETARIA)

				// Cualquier otra ruta: basta con haber iniciado sesión
				.anyRequest().authenticated();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/** Permite que el frontend en Angular (por defecto http://localhost:4200) llame a la API. */
	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(propiedades.origenesPermitidos());
		cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));

		UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
		fuente.registerCorsConfiguration("/api/**", cors);
		return fuente;
	}

}
