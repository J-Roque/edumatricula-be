package edu.upc.sistemas.edumatricula.excepcion;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Manejador global de errores: toda respuesta de error de la API usa el formato Problem Details.
 * <pre>
 * { "status": 404, "title": "Not Found", "detail": "No existe el estudiante con id 7", "instance": "/api/estudiantes/7" }
 * </pre>
 * Los errores de validación agregan el campo "errores" con el mensaje de cada dato inválido:
 * <pre>
 * { "status": 400, "detail": "Los datos enviados no son válidos.", "errores": { "dni": "El DNI debe tener 8 dígitos" } }
 * </pre>
 *
 * <table>
 *   <caption>Códigos de error de la API</caption>
 *   <tr><th>Código</th><th>Cuándo</th><th>Cómo se provoca</th></tr>
 *   <tr><td>400</td><td>Datos inválidos o JSON mal formado</td><td>{@code @Valid} en el controlador</td></tr>
 *   <tr><td>401</td><td>Sin sesión o credenciales incorrectas</td><td>Spring Security</td></tr>
 *   <tr><td>403</td><td>El rol no tiene permiso, o el recurso es de otro usuario</td>
 *       <td>Spring Security, o {@code AccessDeniedException} en el servicio</td></tr>
 *   <tr><td>404</td><td>El recurso no existe</td><td>{@link RecursoNoEncontradoException}</td></tr>
 *   <tr><td>409</td><td>Registro duplicado, o dos usuarios modificaron el mismo dato a la vez</td>
 *       <td>{@link RecursoDuplicadoException}, o el bloqueo optimista ({@code @Version})</td></tr>
 *   <tr><td>422</td><td>Se incumple una regla de negocio</td><td>{@link ReglaNegocioException}</td></tr>
 *   <tr><td>500</td><td>Error no previsto</td><td>Cualquier otra excepción (se registra en el log)</td></tr>
 * </table>
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	static final String MENSAJE_SIN_SESION = "Debe iniciar sesión para acceder a este recurso.";
	static final String MENSAJE_SIN_PERMISO = "No tiene permiso para realizar esta operación.";
	static final String MENSAJE_DATOS_INVALIDOS = "Los datos enviados no son válidos.";
	static final String MENSAJE_JSON_INVALIDO = "El cuerpo de la petición no es un JSON válido.";
	static final String MENSAJE_RUTA_INEXISTENTE = "La ruta solicitada no existe.";
	static final String MENSAJE_CONFLICTO_DATOS =
			"La operación no se puede completar porque entra en conflicto con datos ya registrados.";
	static final String MENSAJE_MODIFICACION_SIMULTANEA =
			"Otro usuario modificó estos datos al mismo tiempo. Actualice la información e intente nuevamente.";
	static final String MENSAJE_ERROR_INESPERADO = "Ocurrió un error inesperado. Intente nuevamente más tarde.";

	// ---------------------------------------------------------------- Seguridad (401 y 403)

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

	// ---------------------------------------------------------------- Errores del negocio (404, 409 y 422)

	@ExceptionHandler(RecursoNoEncontradoException.class)
	ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, excepcion.getMessage());
	}

	@ExceptionHandler(RecursoDuplicadoException.class)
	ProblemDetail recursoDuplicado(RecursoDuplicadoException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, excepcion.getMessage());
	}

	@ExceptionHandler(ReglaNegocioException.class)
	ProblemDetail reglaNegocio(ReglaNegocioException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, excepcion.getMessage());
	}

	/**
	 * Respaldo para las restricciones de la base de datos (unique, foreign key) que el servicio no validó antes.
	 * El detalle técnico va al log y no a la respuesta, para no mostrar nombres de tablas ni SQL.
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail conflictoDeDatos(DataIntegrityViolationException excepcion) {
		log.warn("Restricción de la base de datos incumplida: {}", excepcion.getMostSpecificCause().getMessage());
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, MENSAJE_CONFLICTO_DATOS);
	}

	/**
	 * Dos usuarios modificaron el mismo registro a la vez y el bloqueo optimista ({@code @Version}) rechazó al segundo.
	 * Por ejemplo, dos estudiantes que toman el último cupo de una sección (escenario EP13).
	 */
	@ExceptionHandler(OptimisticLockingFailureException.class)
	ProblemDetail modificacionSimultanea(OptimisticLockingFailureException excepcion) {
		log.info("Modificación simultánea rechazada por el bloqueo optimista: {}", excepcion.getMessage());
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, MENSAJE_MODIFICACION_SIMULTANEA);
	}

	// ---------------------------------------------------------------- Errores de la petición (400, 404 y 405)

	/** Falla un {@code @Valid} sobre el cuerpo JSON: se devuelve el mensaje de cada campo inválido. */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException excepcion,
			HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
		Map<String, String> errores = new LinkedHashMap<>();
		for (FieldError error : excepcion.getBindingResult().getFieldErrors()) {
			errores.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		excepcion.getBindingResult().getGlobalErrors()
				.forEach(error -> errores.putIfAbsent(error.getObjectName(), error.getDefaultMessage()));
		return responder(excepcion, estado, MENSAJE_DATOS_INVALIDOS, errores, cabeceras, peticion);
	}

	/** Falla una validación sobre un parámetro de la ruta o de la URL, por ejemplo {@code @Min(1) Long id}. */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(
			HandlerMethodValidationException excepcion, HttpHeaders cabeceras, HttpStatusCode estado,
			WebRequest peticion) {
		Map<String, String> errores = new LinkedHashMap<>();
		excepcion.getParameterValidationResults().forEach(resultado -> resultado.getResolvableErrors()
				.forEach(error -> errores.putIfAbsent(
						resultado.getMethodParameter().getParameterName(), error.getDefaultMessage())));
		return responder(excepcion, estado, MENSAJE_DATOS_INVALIDOS, errores, cabeceras, peticion);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException excepcion,
			HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
		return responder(excepcion, estado, MENSAJE_JSON_INVALIDO, null, cabeceras, peticion);
	}

	/** Un parámetro no tiene el tipo esperado, por ejemplo /api/estudiantes/abc cuando se espera un número. */
	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException excepcion,
			HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
		String parametro = excepcion instanceof MethodArgumentTypeMismatchException deArgumento
				? deArgumento.getName()
				: excepcion.getPropertyName();
		String detalle = "El valor '%s' no es válido para '%s'.".formatted(excepcion.getValue(), parametro);
		return responder(excepcion, estado, detalle, null, cabeceras, peticion);
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestParameter(
			MissingServletRequestParameterException excepcion, HttpHeaders cabeceras, HttpStatusCode estado,
			WebRequest peticion) {
		String detalle = "Falta el parámetro obligatorio '%s'.".formatted(excepcion.getParameterName());
		return responder(excepcion, estado, detalle, null, cabeceras, peticion);
	}

	@Override
	protected ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException excepcion,
			HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
		return responder(excepcion, estado, MENSAJE_RUTA_INEXISTENTE, null, cabeceras, peticion);
	}

	@Override
	protected ResponseEntity<Object> handleNoHandlerFoundException(NoHandlerFoundException excepcion,
			HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
		return responder(excepcion, estado, MENSAJE_RUTA_INEXISTENTE, null, cabeceras, peticion);
	}

	@Override
	protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
			HttpRequestMethodNotSupportedException excepcion, HttpHeaders cabeceras, HttpStatusCode estado,
			WebRequest peticion) {
		String detalle = "El método %s no está permitido en esta ruta.".formatted(excepcion.getMethod());
		return responder(excepcion, estado, detalle, null, cabeceras, peticion);
	}

	// ---------------------------------------------------------------- Error no previsto (500)

	/** Cualquier otro error: se registra completo en el log y el usuario recibe un mensaje genérico. */
	@ExceptionHandler(Exception.class)
	ProblemDetail errorInesperado(Exception excepcion) {
		log.error("Error no controlado en la API", excepcion);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, MENSAJE_ERROR_INESPERADO);
	}

	private ResponseEntity<Object> responder(Exception excepcion, HttpStatusCode estado, String detalle,
			Map<String, String> errores, HttpHeaders cabeceras, WebRequest peticion) {
		ProblemDetail cuerpo = ProblemDetail.forStatusAndDetail(estado, detalle);
		if (errores != null && !errores.isEmpty()) {
			cuerpo.setProperty("errores", errores);
		}
		return handleExceptionInternal(excepcion, cuerpo, cabeceras, estado, peticion);
	}

}
