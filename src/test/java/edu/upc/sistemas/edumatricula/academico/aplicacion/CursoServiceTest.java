package edu.upc.sistemas.edumatricula.academico.aplicacion;

import edu.upc.sistemas.edumatricula.academico.dominio.Curso;
import edu.upc.sistemas.edumatricula.academico.infraestructura.CursoRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CursoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CursoResponse;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CursoServiceTest {

    @Mock
    private CursoRepository cursoRepository;

    @InjectMocks
    private CursoService cursoService;

    @Test
    @DisplayName("Registrar curso nuevo con créditos mayores que 0")
    void registrarCursoExitoso() {
        CursoRequest req = new CursoRequest("mat101", "Matemática I", 4);

        when(cursoRepository.existsByCodigoIgnoreCase("mat101")).thenReturn(false);
        when(cursoRepository.save(any(Curso.class))).thenAnswer(inv -> {
            Curso c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CursoResponse res = cursoService.registrar(req);

        assertEquals(1L, res.id());
        assertEquals("MAT101", res.codigo());
        assertEquals(4, res.creditos());
        assertTrue(res.activo());
    }

    @Test
    @DisplayName("Rechazar registro de curso con código ya registrado")
    void registrarCursoCodigoDuplicadoLanza409() {
        CursoRequest req = new CursoRequest("MAT101", "Matemática I", 4);
        when(cursoRepository.existsByCodigoIgnoreCase("MAT101")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> cursoService.registrar(req));
        verify(cursoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechazar curso con créditos menores o iguales a")
    void registrarCursoCreditosInvalidosLanza422() {
        CursoRequest req = new CursoRequest("MAT102", "Matemática II", 0);
        when(cursoRepository.existsByCodigoIgnoreCase("MAT102")).thenReturn(false);

        assertThrows(ReglaNegocioException.class, () -> cursoService.registrar(req));
    }

    @Test
    @DisplayName("Listar y actualizar cursos existentes")
    void listarYActualizarCursos() {
        Curso existente = Curso.builder().id(1L).codigo("MAT101").nombre("Mat I").creditos(3).activo(true).build();
        when(cursoRepository.findAll()).thenReturn(List.of(existente));
        assertEquals(1, cursoService.listarTodos().size());

        CursoRequest updateReq = new CursoRequest("MAT101", "Matemática I Actualizada", 4);
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(cursoRepository.existsByCodigoIgnoreCaseAndIdNot("MAT101", 1L)).thenReturn(false);
        when(cursoRepository.save(any(Curso.class))).thenAnswer(inv -> inv.getArgument(0));

        CursoResponse updated = cursoService.actualizar(1L, updateReq);
        assertEquals("Matemática I Actualizada", updated.nombre());
        assertEquals(4, updated.creditos());
    }

    @Test
    @DisplayName("Actualizar curso lanza excepciones por ID inexistente o código duplicado")
    void actualizarCursoErrores() {
        CursoRequest req = new CursoRequest("MAT999", "Curso X", 3);
        when(cursoRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> cursoService.actualizar(99L, req));

        Curso existente = Curso.builder().id(1L).codigo("MAT101").nombre("Mat I").creditos(3).activo(true).build();
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(cursoRepository.existsByCodigoIgnoreCaseAndIdNot("MAT999", 1L)).thenReturn(true);
        assertThrows(RecursoDuplicadoException.class, () -> cursoService.actualizar(1L, req));
    }

    @Test
    @DisplayName("Asignar prerrequisito válido entre dos cursos distintos")
    void asignarPrerrequisitoExitoso() {
        Curso mat1 = Curso.builder().id(1L).codigo("MAT101").nombre("Matemática I").creditos(4).prerrequisitos(new HashSet<>()).build();
        Curso mat2 = Curso.builder().id(2L).codigo("MAT102").nombre("Matemática II").creditos(4).prerrequisitos(new HashSet<>()).build();

        when(cursoRepository.findById(2L)).thenReturn(Optional.of(mat2));
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(mat1));
        when(cursoRepository.save(any(Curso.class))).thenAnswer(inv -> inv.getArgument(0));

        CursoResponse res = cursoService.asignarPrerrequisito(2L, 1L);

        assertEquals(1, res.prerrequisitos().size());
        assertEquals("MAT101", res.prerrequisitos().get(0).codigo());
    }

    @Test
    @DisplayName("Rechazar cuando un curso se asigna como su propio prerrequisito")
    void asignarCursoComoSuPropioPrerrequisitoLanza422() {
        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> cursoService.asignarPrerrequisito(1L, 1L)
        );
        assertTrue(ex.getMessage().contains("prerrequisito de sí mismo"));
        verify(cursoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechazar prerrequisito duplicado o dependencia circular")
    void asignarPrerrequisitoDuplicadoOCircular() {
        Curso mat1 = Curso.builder().id(1L).codigo("MAT101").nombre("Matemática I").creditos(4).prerrequisitos(new HashSet<>()).build();
        Curso mat2 = Curso.builder().id(2L).codigo("MAT102").nombre("Matemática II").creditos(4).prerrequisitos(new HashSet<>(Set.of(mat1))).build();

        when(cursoRepository.findById(2L)).thenReturn(Optional.of(mat2));
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(mat1));

        // Ya existe mat1 como prerrequisito de mat2 -> 409
        assertThrows(RecursoDuplicadoException.class, () -> cursoService.asignarPrerrequisito(2L, 1L));

        // Intentar asignar mat2 como prerrequisito de mat1 -> ciclo -> 422
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(mat1));
        when(cursoRepository.findById(2L)).thenReturn(Optional.of(mat2));
        assertThrows(ReglaNegocioException.class, () -> cursoService.asignarPrerrequisito(1L, 2L));
    }
}
