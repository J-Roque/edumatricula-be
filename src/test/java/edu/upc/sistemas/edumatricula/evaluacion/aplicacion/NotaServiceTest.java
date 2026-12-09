package edu.upc.sistemas.edumatricula.evaluacion.aplicacion;

import edu.upc.sistemas.edumatricula.academico.dominio.Estudiante;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Nota;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.EvaluacionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.NotaRepository;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.NotaRequest;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.RegistroNotasRequest;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotaServiceTest {

    private static final Long SECCION_ID = 1L;
    private static final String CORREO = "docente@edumatricula.local";

    @Mock
    private NotaRepository notaRepository;

    @Mock
    private EvaluacionRepository evaluacionRepository;

    @Mock
    private MatriculaRepository matriculaRepository;

    @Mock
    private EvaluacionService evaluacionService;

    @InjectMocks
    private NotaService notaService;

    private Matricula matricula;
    private Evaluacion evaluacion1;
    private Evaluacion evaluacion2;

    @BeforeEach
    void setUp() {
        Estudiante estudiante = Estudiante.builder()
                .id(1L)
                .codigo("20260001")
                .nombres("Diego Alejandro")
                .apellidos("Flores Mendoza")
                .build();

        matricula = Matricula.builder()
                .id(1L)
                .estudiante(estudiante)
                .estado(EstadoMatricula.ACTIVA)
                .build();

        evaluacion1 = Evaluacion.builder()
                .id(1L)
                .nombre("Examen Parcial")
                .peso(new BigDecimal("50"))
                .build();

        evaluacion2 = Evaluacion.builder()
                .id(2L)
                .nombre("Examen Final")
                .peso(new BigDecimal("50"))
                .build();
    }

    private void prepararDatos(List<Nota> notasExistentes) {
        when(matriculaRepository
                .findBySeccionIdAndEstadoOrderByIdAsc(
                        SECCION_ID, EstadoMatricula.ACTIVA))
                .thenReturn(List.of(matricula));

        when(evaluacionRepository
                .findBySeccion_Id(SECCION_ID))
                .thenReturn(List.of(evaluacion1, evaluacion2));

        when(notaRepository
                .findByEvaluacion_Seccion_Id(SECCION_ID))
                .thenReturn(notasExistentes);
    }

    private RegistroNotasRequest solicitud(
            Long matriculaId,
            Long evaluacionId,
            String valor) {

        return new RegistroNotasRequest(List.of(
                new NotaRequest(
                        matriculaId,
                        evaluacionId,
                        new BigDecimal(valor))));
    }

    @Test
    void debeRegistrarNotasValidas() {
        prepararDatos(List.of());

        when(notaRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var request = new RegistroNotasRequest(List.of(
                new NotaRequest(
                        1L, 1L, new BigDecimal("0")),
                new NotaRequest(
                        1L, 2L, new BigDecimal("20"))));

        var resultado = notaService.registrarNotas(
                SECCION_ID, CORREO, request);

        assertEquals(2, resultado.size());

        assertEquals(new BigDecimal("0"),
                resultado.get(0).valor());

        assertEquals(new BigDecimal("20"),
                resultado.get(1).valor());

        verify(evaluacionService)
                .obtenerSeccionPropia(SECCION_ID, CORREO);

        verify(notaRepository).saveAll(anyList());
    }

    @Test
    void debeActualizarNotaExistente() {
        Nota existente = Nota.builder()
                .id(10L)
                .matricula(matricula)
                .evaluacion(evaluacion1)
                .valor(new BigDecimal("12"))
                .build();

        prepararDatos(List.of(existente));

        when(notaRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = notaService.registrarNotas(
                SECCION_ID,
                CORREO,
                solicitud(1L, 1L, "18"));

        assertEquals(1, resultado.size());
        assertEquals(10L, resultado.get(0).id());

        assertEquals(new BigDecimal("18"),
                resultado.get(0).valor());

        assertEquals(new BigDecimal("18"),
                existente.getValor());

        verify(notaRepository)
                .saveAll(List.of(existente));
    }

    @Test
    void debeRechazarMatriculaNoActivaOAjena() {
        prepararDatos(List.of());

        assertThrows(ReglaNegocioException.class,
                () -> notaService.registrarNotas(
                        SECCION_ID,
                        CORREO,
                        solicitud(99L, 1L, "15")));

        verify(notaRepository, never())
                .saveAll(anyList());
    }

    @Test
    void debeRechazarEvaluacionAjena() {
        prepararDatos(List.of());

        assertThrows(ReglaNegocioException.class,
                () -> notaService.registrarNotas(
                        SECCION_ID,
                        CORREO,
                        solicitud(1L, 99L, "15")));

        verify(notaRepository, never())
                .saveAll(anyList());
    }

    @Test
    void debeRechazarNotasDuplicadasEnSolicitud() {
        prepararDatos(List.of());

        var request = new RegistroNotasRequest(List.of(
                new NotaRequest(
                        1L, 1L, new BigDecimal("15")),
                new NotaRequest(
                        1L, 1L, new BigDecimal("18"))));

        assertThrows(ReglaNegocioException.class,
                () -> notaService.registrarNotas(
                        SECCION_ID, CORREO, request));

        verify(notaRepository, never())
                .saveAll(anyList());
    }

    @Test
    void debeConsultarNotasDeMatriculasActivas() {
        Nota notaActiva = Nota.builder()
                .id(1L)
                .matricula(matricula)
                .evaluacion(evaluacion1)
                .valor(new BigDecimal("16"))
                .build();

        Matricula retirada = Matricula.builder()
                .id(2L)
                .estado(EstadoMatricula.RETIRADA)
                .build();

        Nota notaRetirada = Nota.builder()
                .id(2L)
                .matricula(retirada)
                .evaluacion(evaluacion1)
                .valor(new BigDecimal("14"))
                .build();

        prepararDatos(List.of(notaActiva, notaRetirada));

        var resultado = notaService.consultarNotas(
                SECCION_ID, CORREO);

        assertEquals(SECCION_ID, resultado.seccionId());
        assertEquals(2, resultado.evaluaciones().size());
        assertEquals(1, resultado.estudiantes().size());
        assertEquals(1, resultado.notas().size());

        assertEquals(1L,
                resultado.estudiantes().get(0).matriculaId());

        assertEquals(new BigDecimal("16"),
                resultado.notas().get(0).valor());

        verify(evaluacionService)
                .obtenerSeccionPropia(SECCION_ID, CORREO);
    }

    @Test
    void debeConsultarSeccionSinNotasRegistradas() {
        prepararDatos(List.of());

        var resultado = notaService.consultarNotas(
                SECCION_ID, CORREO);

        assertEquals(2, resultado.evaluaciones().size());
        assertEquals(1, resultado.estudiantes().size());
        assertTrue(resultado.notas().isEmpty());
    }

    @Test
    void debeRechazarRegistroSinPermisos() {
        when(evaluacionService
                .obtenerSeccionPropia(SECCION_ID, CORREO))
                .thenThrow(new AccessDeniedException(
                        "La sección no pertenece al docente autorizado"));

        assertThrows(AccessDeniedException.class,
                () -> notaService.registrarNotas(
                        SECCION_ID,
                        CORREO,
                        solicitud(1L, 1L, "18")));

        verifyNoInteractions(
                notaRepository,
                evaluacionRepository,
                matriculaRepository);
    }

    @Test
    void debeRechazarConsultaSinPermisos() {
        when(evaluacionService
                .obtenerSeccionPropia(SECCION_ID, CORREO))
                .thenThrow(new AccessDeniedException(
                        "La sección no pertenece al docente autorizado"));

        assertThrows(AccessDeniedException.class,
                () -> notaService.consultarNotas(
                        SECCION_ID, CORREO));

        verifyNoInteractions(
                notaRepository,
                evaluacionRepository,
                matriculaRepository);
    }
}