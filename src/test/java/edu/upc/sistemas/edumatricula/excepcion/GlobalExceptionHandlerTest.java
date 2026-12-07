package edu.upc.sistemas.edumatricula.excepcion;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Pruebas del manejador global de errores (T11).
 * Usan un controlador de prueba que provoca cada tipo de error, sin seguridad ni base de datos.
 * Los errores 401 y 403 se prueban con la aplicación completa en AuthControllerTest.
 */
class GlobalExceptionHandlerTest {

	private static final String PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

	private MockMvc mockMvc;

	@BeforeEach
	void configurar() {
		mockMvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	// ---------------------------------------------------------------- 400

	@Test
	void debeResponder400ConElMensajeDeCadaCampoInvalido() throws Exception {
		mockMvc.perform(post("/prueba/estudiantes").contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "nombres": "", "dni": "123" }
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_DATOS_INVALIDOS))
				.andExpect(jsonPath("$.errores.nombres").value("Los nombres son obligatorios"))
				.andExpect(jsonPath("$.errores.dni").value("El DNI debe tener 8 dígitos"));
	}

	@Test
	void debeResponder400SiElJsonEstaMalFormado() throws Exception {
		mockMvc.perform(post("/prueba/estudiantes").contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombres\": "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_JSON_INVALIDO));
	}

	@Test
	void debeResponder400SiUnParametroNoTieneElTipoCorrecto() throws Exception {
		mockMvc.perform(get("/prueba/estudiantes/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("El valor 'abc' no es válido para 'id'."));
	}

	@Test
	void debeResponder400SiUnParametroIncumpleSuValidacion() throws Exception {
		mockMvc.perform(get("/prueba/estudiantes/0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_DATOS_INVALIDOS))
				.andExpect(jsonPath("$.errores.id").value("El id debe ser mayor que 0"));
	}

	@Test
	void debeResponder400SiFaltaUnParametroObligatorio() throws Exception {
		mockMvc.perform(get("/prueba/reporte"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Falta el parámetro obligatorio 'periodoId'."));
	}

	// ---------------------------------------------------------------- 404 y 405

	@Test
	void debeResponder404SiElRecursoNoExiste() throws Exception {
		mockMvc.perform(get("/prueba/estudiantes/99"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("No existe el estudiante con id 99"))
				.andExpect(jsonPath("$.instance").value("/prueba/estudiantes/99"));
	}

	@Test
	void debeResponder404SiLaRutaNoExiste() throws Exception {
		mockMvc.perform(get("/prueba/ruta-que-no-existe"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_RUTA_INEXISTENTE));
	}

	@Test
	void debeResponder405SiElMetodoNoEstaPermitido() throws Exception {
		mockMvc.perform(delete("/prueba/estudiantes"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.detail").value("El método DELETE no está permitido en esta ruta."));
	}

	// ---------------------------------------------------------------- 409 y 422

	@Test
	void debeResponder409SiElRegistroEstaDuplicado() throws Exception {
		mockMvc.perform(get("/prueba/duplicado"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Ya existe un estudiante con el DNI 12345678"));
	}

	@Test
	void debeResponder409SinMostrarElSqlSiFallaUnaRestriccionDeLaBaseDeDatos() throws Exception {
		mockMvc.perform(get("/prueba/restriccion-bd"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_CONFLICTO_DATOS))
				.andExpect(content().string(not(containsString("uk_estudiante_dni"))));
	}

	@Test
	void debeResponder409SiDosUsuariosModificanElMismoRegistroALaVez() throws Exception {
		mockMvc.perform(get("/prueba/modificacion-simultanea"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_MODIFICACION_SIMULTANEA));
	}

	@Test
	void debeResponder403SiElServicioDetectaQueElRecursoEsDeOtroUsuario() throws Exception {
		mockMvc.perform(get("/prueba/recurso-ajeno"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_SIN_PERMISO));
	}

	@Test
	void debeResponder422SiSeIncumpleUnaReglaDeNegocio() throws Exception {
		mockMvc.perform(get("/prueba/regla-negocio"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.status").value(422))
				.andExpect(jsonPath("$.detail").value("La sección IS303-A ya no tiene vacantes"));
	}

	// ---------------------------------------------------------------- 500

	@Test
	void debeResponder500ConUnMensajeGenericoSinDetallesInternos() throws Exception {
		mockMvc.perform(get("/prueba/error-inesperado"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.MENSAJE_ERROR_INESPERADO))
				.andExpect(content().string(not(containsString("NullPointerException"))));
	}

	// ---------------------------------------------------------------- Controlador de prueba

	record EstudianteRequest(
			@NotBlank(message = "Los nombres son obligatorios") String nombres,
			@Size(min = 8, max = 8, message = "El DNI debe tener 8 dígitos") String dni) {
	}

	@RestController
	static class ControladorDePrueba {

		@PostMapping("/prueba/estudiantes")
		String registrar(@Valid @RequestBody EstudianteRequest estudiante) {
			return "ok";
		}

		@GetMapping("/prueba/estudiantes/{id}")
		String buscar(@PathVariable @Min(value = 1, message = "El id debe ser mayor que 0") Long id) {
			throw new RecursoNoEncontradoException("No existe el estudiante con id " + id);
		}

		@GetMapping("/prueba/reporte")
		String reporte(@RequestParam Long periodoId) {
			return "ok";
		}

		@GetMapping("/prueba/duplicado")
		String duplicado() {
			throw new RecursoDuplicadoException("Ya existe un estudiante con el DNI 12345678");
		}

		@GetMapping("/prueba/restriccion-bd")
		String restriccionBaseDeDatos() {
			throw new DataIntegrityViolationException("could not execute statement [uk_estudiante_dni]");
		}

		@GetMapping("/prueba/modificacion-simultanea")
		String modificacionSimultanea() {
			throw new ObjectOptimisticLockingFailureException("Seccion", 1L);
		}

		@GetMapping("/prueba/recurso-ajeno")
		String recursoAjeno() {
			throw new AccessDeniedException("La sección no pertenece al docente");
		}

		@GetMapping("/prueba/regla-negocio")
		String reglaNegocio() {
			throw new ReglaNegocioException("La sección IS303-A ya no tiene vacantes");
		}

		@GetMapping("/prueba/error-inesperado")
		String errorInesperado() {
			throw new NullPointerException("valor nulo en un campo interno");
		}

	}

}
