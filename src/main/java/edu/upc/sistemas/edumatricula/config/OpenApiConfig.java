package edu.upc.sistemas.edumatricula.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentación de la API en Swagger UI (/swagger-ui.html).
 * Agrega el botón "Authorize" para pegar el token que devuelve POST /api/auth/login.
 */
@Configuration
public class OpenApiConfig {

	private static final String ESQUEMA_TOKEN = "bearerAuth";

	@Bean
	OpenAPI documentacionApi() {
		SecurityScheme token = new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")
				.description("Token obtenido en POST /api/auth/login");

		return new OpenAPI()
				.info(new Info()
						.title("API de EduMatrícula")
						.version("v1")
						.description("Matrícula y registro de notas de una institución educativa"))
				.components(new Components().addSecuritySchemes(ESQUEMA_TOKEN, token))
				.addSecurityItem(new SecurityRequirement().addList(ESQUEMA_TOKEN));
	}

}
