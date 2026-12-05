package edu.upc.sistemas.edumatricula.excepcion;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Convierte las excepciones en respuestas de error con el formato Problem Details:
 * <pre>{ "status": 401, "title": "Unauthorized", "detail": "Correo o contraseña incorrectos" }</pre>
 * Por ahora maneja los errores de autenticación y permisos; los demás (400, 404, 409, 422)
 * se agregan con el manejador global de excepciones.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	static final String MENSAJE_SIN_SESION = "Debe iniciar sesión para acceder a este recurso.";
	static final String MENSAJE_SIN_PERMISO = "No tiene permiso para realizar esta operación.";

	@ExceptionHandler(CredencialesInvalidasException.class)
	ProblemDetail credencialesInvalidas(CredencialesInvalidasException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, excepcion.getMessage());
	}

	@ExceptionHandler(AuthenticationException.class)
	ProblemDetail sinSesion(AuthenticationException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, MENSAJE_SIN_SESION);
	}

	@ExceptionHandler(AccessDeniedException.class)
	ProblemDetail sinPermiso(AccessDeniedException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, MENSAJE_SIN_PERMISO);
	}

}
