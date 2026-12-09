package edu.upc.sistemas.edumatricula.academico.interfaces.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.upc.sistemas.edumatricula.academico.dominio.PeriodoAcademico;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PeriodoControllerTest {

	private static final String ESTUDIANTE = "estudiante.periodo@edumatricula.local";
	private static final String CONTRASENA = "Estudiante2026!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PeriodoAcademicoRepository periodoRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void prepararDatos() {
		if (!usuarioRepository.existsByCorreo(ESTUDIANTE)) {
			usuarioRepository.save(new Usuario(ESTUDIANTE, passwordEncoder.encode(CONTRASENA), Rol.ESTUDIANTE));
		}
		if (!periodoRepository.existsByCodigoIgnoreCase("VIGENTE-T")) {
			LocalDate hoy = LocalDate.now();
			periodoRepository.save(PeriodoAcademico.builder().codigo("VIGENTE-T").inicioMatricula(hoy.minusDays(1))
					.finMatricula(hoy.plusDays(5)).finRetiro(hoy.plusDays(10)).maxCreditos(22).build());
		}
	}

	@Test
	void elEstudianteObtieneElPeriodoConMatriculaAbierta() throws Exception {
		mockMvc.perform(get("/api/periodos/vigente").header(HttpHeaders.AUTHORIZATION, token(ESTUDIANTE, CONTRASENA)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.codigo").value("VIGENTE-T"))
				.andExpect(jsonPath("$.id").isNumber());
	}

	@Test
	void elEstudianteSigueSinPoderListarNiCrearPeriodos() throws Exception {
		String token = token(ESTUDIANTE, CONTRASENA);
		mockMvc.perform(get("/api/periodos").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isForbidden());
	}

	@Test
	void laSecretariaSigueListandoPeriodos() throws Exception {
		mockMvc.perform(get("/api/periodos")
						.header(HttpHeaders.AUTHORIZATION, token("secretaria@edumatricula.local", "Secretaria2026!")))
				.andExpect(status().isOk());
	}

	private String token(String correo, String contrasena) throws Exception {
		String cuerpo = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"correo\":\"" + correo + "\",\"contrasena\":\"" + contrasena + "\"}"))
				.andReturn().getResponse().getContentAsString();
		return "Bearer " + JsonPath.read(cuerpo, "$.token");
	}
}
