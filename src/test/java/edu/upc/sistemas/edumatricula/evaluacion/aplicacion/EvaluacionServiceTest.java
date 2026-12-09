package edu.upc.sistemas.edumatricula.evaluacion.aplicacion;

import edu.upc.sistemas.edumatricula.academico.dominio.Docente;
import edu.upc.sistemas.edumatricula.academico.dominio.Seccion;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.EvaluacionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.EvaluacionRequest;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.RegistroEvaluacionesRequest;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EvaluacionServiceTest {

    private static final Long SECCION_ID = 1L;
    private static final String CORREO = "docente@edumatricula.local";

    @Mock
    private SeccionRepository seccionRepository;

    @Mock
    private EvaluacionRepository evaluacionRepository;

    @InjectMocks
    private EvaluacionService evaluacionService;

    private Seccion seccion;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder()
                .id(1L)
                .correo(CORREO)
                .rol(Rol.DOCENTE)
                .activo(true)
                .build();

        Docente docente = Docente.builder()
                .id(1L)
                .usuario(usuario)
                .build();

        seccion = Seccion.builder()
                .id(SECCION_ID)
                .codigo("IS101-A")
                .docente(docente)
                .build();
    }

    private RegistroEvaluacionesRequest solicitudValida() {
        return new RegistroEvaluacionesRequest(List.of(
                new EvaluacionRequest(
                        "Practica Calificada 1",
                        new BigDecimal("30")),
                new EvaluacionRequest(
                        "Examen Parcial",
                        new BigDecimal("30")),
                new EvaluacionRequest(
                        "Examen Final",
                        new BigDecimal("40"))));
    }

    private void prepararSeccionSinEvaluaciones() {
        when(seccionRepository.findConBloqueoById(SECCION_ID))
                .thenReturn(Optional.of(seccion));

        when(evaluacionRepository.findBySeccion_Id(SECCION_ID))
                .thenReturn(List.of());
    }

    @Test
    void debeRegistrarEvaluacionesConPesoTotalDeCien() {
        prepararSeccionSinEvaluaciones();

        when(evaluacionRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = evaluacionService.registrarEvaluaciones(
                SECCION_ID, CORREO, solicitudValida());

        assertEquals(3, resultado.size());

        assertEquals("Practica Calificada 1",
                resultado.get(0).nombre());

        assertEquals(new BigDecimal("30"),
                resultado.get(0).peso());

        verify(evaluacionRepository).saveAll(anyList());
    }

    @Test
    void debeRechazarPesosQueNoSumenCien() {
        prepararSeccionSinEvaluaciones();

        var request = new RegistroEvaluacionesRequest(List.of(
                new EvaluacionRequest(
                        "Examen Parcial",
                        new BigDecimal("30")),
                new EvaluacionRequest(
                        "Examen Final",
                        new BigDecimal("40"))));

        assertThrows(ReglaNegocioException.class,
                () -> evaluacionService.registrarEvaluaciones(
                        SECCION_ID, CORREO, request));

        verify(evaluacionRepository, never())
                .saveAll(anyList());
    }

    @Test
    void debeRechazarNombresDuplicados() {
        prepararSeccionSinEvaluaciones();

        var request = new RegistroEvaluacionesRequest(List.of(
                new EvaluacionRequest(
                        "Examen Parcial",
                        new BigDecimal("50")),
                new EvaluacionRequest(
                        " examen parcial ",
                        new BigDecimal("50"))));

        assertThrows(RecursoDuplicadoException.class,
                () -> evaluacionService.registrarEvaluaciones(
                        SECCION_ID, CORREO, request));

        verify(evaluacionRepository, never())
                .saveAll(anyList());
    }

    @Test
    void debeRechazarSeccionConEvaluacionesExistentes() {
        when(seccionRepository.findConBloqueoById(SECCION_ID))
                .thenReturn(Optional.of(seccion));

        when(evaluacionRepository.findBySeccion_Id(SECCION_ID))
                .thenReturn(List.of(Evaluacion.builder()
                        .id(1L)
                        .seccion(seccion)
                        .nombre("Examen Parcial")
                        .peso(new BigDecimal("100"))
                        .build()));

        assertThrows(RecursoDuplicadoException.class,
                () -> evaluacionService.registrarEvaluaciones(
                        SECCION_ID, CORREO, solicitudValida()));

        verify(evaluacionRepository, never())
                .saveAll(anyList());
    }

    @Test
    void debeRechazarSeccionInexistente() {
        when(seccionRepository.findConBloqueoById(SECCION_ID))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> evaluacionService.registrarEvaluaciones(
                        SECCION_ID, CORREO, solicitudValida()));

        verifyNoInteractions(evaluacionRepository);
    }

    @Test
    void debeRechazarDocenteDeOtraSeccion() {
        when(seccionRepository.findConBloqueoById(SECCION_ID))
                .thenReturn(Optional.of(seccion));

        assertThrows(AccessDeniedException.class,
                () -> evaluacionService.registrarEvaluaciones(
                        SECCION_ID,
                        "otro.docente@edumatricula.local",
                        solicitudValida()));

        verifyNoInteractions(evaluacionRepository);
    }

    @Test
    void debeRechazarDocenteInactivo() {
        usuario.desactivar();

        when(seccionRepository.findConBloqueoById(SECCION_ID))
                .thenReturn(Optional.of(seccion));

        assertThrows(AccessDeniedException.class,
                () -> evaluacionService.registrarEvaluaciones(
                        SECCION_ID, CORREO, solicitudValida()));

        verifyNoInteractions(evaluacionRepository);
    }
}