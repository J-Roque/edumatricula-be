
package edu.upc.sistemas.edumatricula;

import com.jayway.jsonpath.JsonPath;
import edu.upc.sistemas.edumatricula.TestcontainersConfiguration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Testcontainers(disabledWithoutDocker = true)
class MatriculaConcurrenciaPostgresTest {

    private static final String SECRETARIA = "secretaria@edumatricula.local";

    private static final String ESTUDIANTE_A = "concurrencia.a@edumatricula.local";

    private static final String ESTUDIANTE_B = "concurrencia.b@edumatricula.local";

    private static final String PASSWORD = "PruebaT252026!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String tokenEstudianteA;
    private String tokenEstudianteB;

    private Long seccionId;

    @BeforeEach
    void prepararDatos() throws Exception {

        String tokenSecretaria = iniciarSesion(
                SECRETARIA, "Secretaria2026!");

        crearEstudiante(
                tokenSecretaria,
                ESTUDIANTE_A,
                "Diego",
                "00000011",
                "900000011");

        crearEstudiante(
                tokenSecretaria,
                ESTUDIANTE_B,
                "Andrea",
                "00000012",
                "900000012");

        Long docenteId = crear(
                tokenSecretaria,
                "/api/docentes",
                """
                        {
                            "nombres": "Carlos",
                            "apellidos": "Docente Prueba",
                            "especialidad": "Ingenieria de Sistemas",
                            "correo": "docente.concurrencia@edumatricula.local",
                            "telefono": "900000013",
                            "correo_per": "900000013@example.com",
                            "passwordInicial": "%s"
                        }
                        """.formatted(PASSWORD));

        Long cursoId = crear(
                tokenSecretaria,
                "/api/cursos",
                """
                        {
                            "codigo": "IS201",
                            "nombre": "Programacion Concurrente",
                            "creditos": 4
                        }
                        """);

        LocalDate hoy = LocalDate.now();

        Long periodoId = crear(
                tokenSecretaria,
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
                tokenSecretaria,
                "/api/secciones",
                """
                        {
                            "periodoId": %d,
                            "cursoId": %d,
                            "docenteId": %d,
                            "codigo": "IS201-A",
                            "vacantes": 1,
                            "aula": "A201",
                            "horarios": [
                                {
                                    "diaSemana": "LUNES",
                                    "horaInicio": "10:00",
                                    "horaFin": "12:00"
                                }
                            ]
                        }
                        """.formatted(
                        periodoId,
                        cursoId,
                        docenteId));

        tokenEstudianteA = iniciarSesion(
                ESTUDIANTE_A, PASSWORD);

        tokenEstudianteB = iniciarSesion(
                ESTUDIANTE_B, PASSWORD);
    }

    @Test
    void ep13_soloUnEstudianteDebeObtenerLaUltimaVacante()
            throws Exception {

        assertEquals(0L, contarMatriculasActivas());

        CountDownLatch preparados = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<Integer> solicitudA = executor.submit(() -> {
                preparados.countDown();

                if (!iniciar.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Tiempo agotado esperando el inicio");
                }

                return intentarMatricula(tokenEstudianteA);
            });

            Future<Integer> solicitudB = executor.submit(() -> {
                preparados.countDown();

                if (!iniciar.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Tiempo agotado esperando el inicio");
                }

                return intentarMatricula(tokenEstudianteB);
            });

            assertTrue(
                    preparados.await(10, TimeUnit.SECONDS),
                    "Ambas solicitudes deben estar preparadas");

            // Liberamos las dos solicitudes simultáneamente.
            iniciar.countDown();

            int resultadoA = solicitudA.get(
                    30, TimeUnit.SECONDS);

            int resultadoB = solicitudB.get(
                    30, TimeUnit.SECONDS);

            // Exactamente un estudiante debe obtener HTTP 201.
            boolean matriculaAExitosa = resultadoA == 201;
            boolean matriculaBExitosa = resultadoB == 201;

            assertNotEquals(
                    matriculaAExitosa,
                    matriculaBExitosa,
                    "Solo un estudiante debe conseguir la vacante. "
                            + "Resultados: A=" + resultadoA
                            + ", B=" + resultadoB);

            int resultadoRechazado = matriculaAExitosa ? resultadoB : resultadoA;

            // El otro debe recibir un conflicto o una regla de negocio.
            assertTrue(
                    resultadoRechazado == 409
                            || resultadoRechazado == 422,
                    "La segunda matrícula debe ser rechazada. "
                            + "HTTP recibido: " + resultadoRechazado);

            // La base de datos nunca debe superar una vacante.
            assertEquals(
                    1L,
                    contarMatriculasActivas(),
                    "Debe existir exactamente una matrícula activa");
        } finally {
            iniciar.countDown();
            executor.shutdownNow();
        }
    }

    private int intentarMatricula(String token) throws Exception {

        return mockMvc.perform(
                post("/api/matriculas")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seccionIds": [%d]
                                }
                                """.formatted(seccionId)))
                .andReturn()
                .getResponse()
                .getStatus();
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

    private void crearEstudiante(
            String token,
            String correo,
            String nombres,
            String dni,
            String telefono) throws Exception {

        crear(
                token,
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
            String token,
            String ruta,
            String cuerpo) throws Exception {

        String respuesta = mockMvc.perform(
                post(ruta)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number id = JsonPath.read(respuesta, "$.id");
        return id.longValue();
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
                                """.formatted(correo, contrasena)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return "Bearer " + JsonPath.read(respuesta, "$.token");
    }
}
