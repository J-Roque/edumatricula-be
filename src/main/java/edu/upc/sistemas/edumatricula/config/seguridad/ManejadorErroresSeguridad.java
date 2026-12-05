package edu.upc.sistemas.edumatricula.config.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Los errores 401 y 403 ocurren en los filtros de seguridad, antes de llegar a los controladores.
 * Esta clase los envía al GlobalExceptionHandler para que todas las respuestas de error
 * tengan el mismo formato (Problem Details).
 */
@Component
public class ManejadorErroresSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final HandlerExceptionResolver resolvedorExcepciones;

	public ManejadorErroresSeguridad(
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolvedorExcepciones) {
		this.resolvedorExcepciones = resolvedorExcepciones;
	}

	/** Sin token o con un token inválido o vencido: 401. */
	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException excepcion) {
		resolvedorExcepciones.resolveException(request, response, null, excepcion);
	}

	/** Con token válido, pero el rol no tiene permiso para la ruta: 403. */
	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException excepcion) {
		resolvedorExcepciones.resolveException(request, response, null, excepcion);
	}

}
