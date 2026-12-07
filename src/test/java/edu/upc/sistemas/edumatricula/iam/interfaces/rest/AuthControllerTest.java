package edu.upc.sistemas.edumatricula.iam.interfaces.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.upc.sistemas.edumatricula.excepcion.CredencialesInvalidasException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

/**
 * Pruebas de la API de inicio de sesión con la aplicación completa (Security + base de datos H2).
 * Los códigos EPxx corresponden a los escenarios de prueba del informe.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

	private static final String SECRETARIA = "secretaria@edumatricula.local";
	private static final String CONTRASENA_SECRETARIA = "Secretaria2026!";
	private static final String ESTUDIANTE = "estudiante.prueba@edumatricula.local";
	private static final String CONTRASENA_ESTUDIANTE = "Estudiante2026!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void crearEstudianteDePrueba() {
		if (!usuarioRepository.existsByCorreo(ESTUDIANTE)) {
			usuarioRepository.save(new Usuario(
					ESTUDIANTE, passwordEncoder.encode(CONTRASENA_ESTUDIANTE), Rol.ESTUDIANTE));
		}
	}

	@Test
	void ep01_debeIniciarSesionYDevolverTokenConRol() throws Exception {
		mockMvc.perform(login(SECRETARIA, CONTRASENA_SECRETARIA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.rol").value("SECRETARIA"));
	}

	@Test
	void ep02_debeResponder401ConContrasenaIncorrecta() throws Exception {
		mockMvc.perform(login(SECRETARIA, "contrasenaEquivocada"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value(CredencialesInvalidasException.MENSAJE));
	}

	@Test
	void ep03_debeResponder403SiUnEstudianteEntraAUnaRutaDeSecretaria() throws Exception {
		String token = iniciarSesion(ESTUDIANTE, CONTRASENA_ESTUDIANTE);

		mockMvc.perform(get("/api/estudiantes").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value("No tiene permiso para realizar esta operación."));
	}

	@Test
	void debeResponder401SinToken() throws Exception {
		mockMvc.perform(get("/api/estudiantes"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Debe iniciar sesión para acceder a este recurso."));
	}

	@Test
	void debeResponder401ConTokenInvalido() throws Exception {
		mockMvc.perform(get("/api/estudiantes").header(HttpHeaders.AUTHORIZATION, "Bearer token-falso"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void debeResponder400SiFaltaElCorreo() throws Exception {
		mockMvc.perform(login("", CONTRASENA_SECRETARIA))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.correo").value("El correo es obligatorio"));
	}

	private String iniciarSesion(String correo, String contrasena) throws Exception {
		String respuesta = mockMvc.perform(login(correo, contrasena))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(respuesta, "$.token");
	}

	private static RequestBuilder login(String correo, String contrasena) {
		String cuerpo = """
				{ "correo": "%s", "contrasena": "%s" }
				""".formatted(correo, contrasena);
		return post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo);
	}

}
