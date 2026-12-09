package edu.upc.sistemas.edumatricula.integracion;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:t25_mvc;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class MatriculaNotasIntegrationTest {

    private static final String SECRETARIA = "secretaria@edumatricula.local";

    private static final String DOCENTE_A = "docente.a.t25@edumatricula.local";

    private static final String DOCENTE_B = "docente.b.t25@edumatricula.local";

    private static final String ESTUDIANTE_A = "estudiante.a.t25@edumatricula.local";

    private static final String ESTUDIANTE_B = "estudiante.b.t25@edumatricula.local";

    private static final String PASSWORD = "PruebaT252026!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String tokenSecretaria;
    private String tokenDocenteA;
    private String tokenDocenteB;
    private String tokenEstudianteA;
    private String tokenEstudianteB;

    private Long seccionId;

    @BeforeEach
    void prepararDatos() throws Exception {

        tokenSecretaria = iniciarSesion(
                SECRETARIA, "Secretaria2026!");

        Long docenteAId = crearDocente(
                DOCENTE_A, "Carlos", "900000001");

        crearDocente(
                DOCENTE_B, "Maria", "900000002");

        crearEstudiante(
                ESTUDIANTE_A, "Diego",
                "00000001", "900000003");

        crearEstudiante(
                ESTUDIANTE_B, "Andrea",
                "00000002", "900000004");

        Long cursoId = crear(
                "/api/cursos",
                """
                        {
                            "codigo": "IS101",
                            "nombre": "Fundamentos de Programacion",
                            "creditos": 4
                        }
                        """);

        LocalDate hoy = LocalDate.now();

        Long periodoId = crear(
                "/api/periodos",
                """
                        {
                            "codigo": "2026-2",
                            "inicioMatricula": "%s",
                            "finMatricula": "%s",
                            "finRetiro": "%s",
                            "maxCreditos": 22
                        }
                        """.formatted(
                        hoy.minusDays(1),
                        hoy.plusDays(5),
                        hoy.plusDays(10)));

        seccionId = crear(
                "/api/secciones",
                """
                        {
                            "periodoId": %d,
                            "cursoId": %d,
                            "docenteId": %d,
                            "codigo": "IS101-A",
                            "vacantes": 1,
                            "aula": "A101",
                            "horarios": [
                                {
                                    "diaSemana": "LUNES",
                                    "horaInicio": "08:00",
                                    "horaFin": "10:00"
                                }
                            ]
                        }
                        """.formatted(
                        periodoId,
                        cursoId,
                        docenteAId));

        tokenDocenteA = iniciarSesion(
                DOCENTE_A, PASSWORD);

        tokenDocenteB = iniciarSesion(
                DOCENTE_B, PASSWORD);

        tokenEstudianteA = iniciarSesion(
                ESTUDIANTE_A, PASSWORD);

        tokenEstudianteB = iniciarSesion(
                ESTUDIANTE_B, PASSWORD);
    }

    @Test
    void ep07_debeRegistrarMatriculaValidaYConsumirVacante()
            throws Exception {

        assertEquals(0L, contarMatriculasActivas());

        mockMvc.perform(post("/api/matriculas")
                .header(HttpHeaders.AUTHORIZATION,
                        tokenEstudianteA)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "seccionIds": [%d]
                        }
                        """.formatted(seccionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].seccionId")
                        .value(seccionId.intValue()))
                .andExpect(jsonPath("$[0].estado")
                        .value("ACTIVA"))
                .andExpect(jsonPath("$[0].creditos")
                        .value(4));

        assertEquals(1L, contarMatriculasActivas());

        // La única vacante ya está ocupada.
        mockMvc.perform(post("/api/matriculas")
                .header(HttpHeaders.AUTHORIZATION,
                        tokenEstudianteB)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "seccionIds": [%d]
                        }
                        """.formatted(seccionId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail")
                        .value(containsStringIgnoringCase(
                                "vacante")));

        assertEquals(1L, contarMatriculasActivas());
    }

    @Test
    void ep17_debeRechazarNotasDeUnaSeccionAjena()
            throws Exception {

        String respuestaMatricula = mockMvc.perform(
                post("/api/matriculas")
                        .header(HttpHeaders.AUTHORIZATION,
                                tokenEstudianteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seccionIds": [%d]
                                }
                                """.formatted(seccionId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long matriculaId = leerId(
                respuestaMatricula, "$[0].id");

        String respuestaEvaluacion = mockMvc.perform(
                post("/api/secciones/{id}/evaluaciones",
                        seccionId)
                        .header(HttpHeaders.AUTHORIZATION,
                                tokenDocenteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "evaluaciones": [
                                        {
                                            "nombre": "Examen Final",
                                            "peso": 100
                                        }
                                    ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long evaluacionId = leerId(
                respuestaEvaluacion, "$[0].id");

        // El docente propietario registra una nota válida.
        mockMvc.perform(
                put("/api/secciones/{id}/notas", seccionId)
                        .header(HttpHeaders.AUTHORIZATION,
                                tokenDocenteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoNota(
                                matriculaId, evaluacionId, 15)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].valor").value(15));

        // Un docente ajeno intenta modificar la nota.
        mockMvc.perform(
                put("/api/secciones/{id}/notas", seccionId)
                        .header(HttpHeaders.AUTHORIZATION,
                                tokenDocenteB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoNota(
                                matriculaId, evaluacionId, 18)))
                .andExpect(status().isForbidden());

        // La nota original debe permanecer intacta.
        mockMvc.perform(
                get("/api/secciones/{id}/notas", seccionId)
                        .header(HttpHeaders.AUTHORIZATION,
                                tokenDocenteA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notas.length()")
                        .value(1))
                .andExpect(jsonPath("$.notas[0].valor")
                        .value(15));
    }

    private Long contarMatriculasActivas() {
        return jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM matricula
                        WHERE seccion_id = ?
                          AND estado = 'ACTIVA'
                        """,
                Long.class,
                seccionId);
    }

    private Long crearDocente(
            String correo,
            String nombres,
            String telefono) throws Exception {

        return crear(
                "/api/docentes",
                """
                        {
                            "nombres": "%s",
                            "apellidos": "Docente Prueba",
                            "especialidad": "Ingenieria de Sistemas",
                            "correo": "%s",
                            "telefono": "%s",
                            "correo_per": "%s@example.com",
                            "passwordInicial": "%s"
                        }
                        """.formatted(
                        nombres,
                        correo,
                        telefono,
                        telefono,
                        PASSWORD));
    }

    private Long crearEstudiante(
            String correo,
            String nombres,
            String dni,
            String telefono) throws Exception {

        return crear(
                "/api/estudiantes",
                """
                        {
                            "nombres": "%s",
                            "apellidos": "Estudiante Prueba",
                            "dni": "%s",
                            "correo": "%s",
                            "carrera": "Ingenieria de Sistemas",
                            "telefono": "%s",
                            "correo_per": "%s@example.com",
                            "passwordInicial": "%s"
                        }
                        """.formatted(
                        nombres,
                        dni,
                        correo,
                        telefono,
                        telefono,
                        PASSWORD));
    }

    private Long crear(
            String ruta,
            String cuerpo) throws Exception {

        String respuesta = mockMvc.perform(post(ruta)
                .header(HttpHeaders.AUTHORIZATION,
                        tokenSecretaria)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return leerId(respuesta, "$.id");
    }

    private String iniciarSesion(
            String correo,
            String contrasena) throws Exception {

        String respuesta = mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "correo": "%s",
                                    "contrasena": "%s"
                                }
                                """.formatted(
                                correo, contrasena)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return "Bearer " + JsonPath.read(respuesta, "$.token");
    }

    private Long leerId(String respuesta, String ruta) {
        Number id = JsonPath.read(respuesta, ruta);
        return id.longValue();
    }

    private String cuerpoNota(
            Long matriculaId,
            Long evaluacionId,
            int valor) {

        return """
                {
                    "notas": [
                        {
                            "matriculaId": %d,
                            "evaluacionId": %d,
                            "valor": %d
                        }
                    ]
                }
                """.formatted(
                matriculaId, evaluacionId, valor);
    }
}