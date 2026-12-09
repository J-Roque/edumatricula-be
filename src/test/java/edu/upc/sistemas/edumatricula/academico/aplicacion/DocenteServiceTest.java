package edu.upc.sistemas.edumatricula.academico.aplicacion;
import edu.upc.sistemas.edumatricula.academico.dominio.Docente;
import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;
import edu.upc.sistemas.edumatricula.academico.infraestructura.DocenteRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.DocenteRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.DocenteResponse;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocenteServiceTest {

    @Mock
    private DocenteRepository docenteRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SeccionRepository seccionRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DocenteService docenteService;

    @Test
    @DisplayName("Registrar docente con correo no registrado crea usuario con rol DOCENTE")
    void registrarDocenteExitoso() {
        DocenteRequest req = new DocenteRequest(
                "Milton", "Malca", "Ingeniería de Software", "mmalca@computron.edu.pe", "Docente2026!"
        );

        when(usuarioRepository.existsByCorreo("mmalca@computron.edu.pe")).thenReturn(false);
        when(passwordEncoder.encode("Docente2026!")).thenReturn("hash_docente");
        when(docenteRepository.save(any(Docente.class))).thenAnswer(inv -> {
            Docente d = inv.getArgument(0);
            d.setId(1L);
            return d;
        });

        DocenteResponse res = docenteService.registrar(req);

        assertEquals(1L, res.id());
        assertEquals("mmalca@computron.edu.pe", res.correo());
        assertTrue(res.activo());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals(Rol.DOCENTE, captor.getValue().getRol());
        assertTrue(captor.getValue().estaActivo());
    }

    @Test
    @DisplayName("Rechazar registro de docente cuando el correo ya existe")
    void registrarDocenteCorreoDuplicadoLanza409() {
        DocenteRequest req = new DocenteRequest(
                "Milton", "Malca", "Sistemas", "duplicado@computron.edu.pe", null
        );
        when(usuarioRepository.existsByCorreo("duplicado@computron.edu.pe")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> docenteService.registrar(req));
        verify(docenteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Listar y actualizar docente correctamente")
    void listarYActualizarDocente() {
        Usuario u = Usuario.builder().correo("doc@computron.edu.pe").rol(Rol.DOCENTE).activo(true).build();
        Docente d = Docente.builder().id(1L).nombres("Carlos").apellidos("Ramos").especialidad("Contabilidad").usuario(u).build();

        when(docenteRepository.findAll()).thenReturn(List.of(d));
        assertEquals(1, docenteService.listarTodos().size());

        DocenteRequest updateReq = new DocenteRequest(
                "Carlos Alberto", "Ramos", "Finanzas", "nuevo.doc@computron.edu.pe", null
        );
        when(docenteRepository.findById(1L)).thenReturn(Optional.of(d));
        when(usuarioRepository.existsByCorreo("nuevo.doc@computron.edu.pe")).thenReturn(false);
        when(docenteRepository.save(any(Docente.class))).thenAnswer(inv -> inv.getArgument(0));

        DocenteResponse updated = docenteService.actualizar(1L, updateReq);
        assertEquals("Carlos Alberto", updated.nombres());
        assertEquals("Finanzas", updated.especialidad());
        assertEquals("nuevo.doc@computron.edu.pe", updated.correo());
    }

    @Test
    @DisplayName("Rechazar con ReglaNegocioException al desactivar docente con secciones abiertas")
    void desactivarDocenteConSeccionesAbiertasLanza422() {
        Usuario u = Usuario.builder().correo("doc@computron.edu.pe").rol(Rol.DOCENTE).activo(true).build();
        Docente d = Docente.builder().id(5L).nombres("Milton").apellidos("Malca").especialidad("Sistemas").usuario(u).build();

        when(docenteRepository.findById(5L)).thenReturn(Optional.of(d));
        when(seccionRepository.existsByDocenteIdAndPeriodoEstado(5L, EstadoPeriodo.ABIERTO)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> docenteService.cambiarEstado(5L, false)
        );

        assertTrue(ex.getMessage().contains("secciones abiertas"));
        assertTrue(u.estaActivo());
        verify(docenteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Permitir desactivar docente cuando no tiene secciones abiertas")
    void desactivarDocenteSinSeccionesAbiertasExitoso() {
        Usuario u = Usuario.builder().correo("doc@computron.edu.pe").rol(Rol.DOCENTE).activo(true).build();
        Docente d = Docente.builder().id(5L).nombres("Milton").apellidos("Malca").especialidad("Sistemas").usuario(u).build();

        when(docenteRepository.findById(5L)).thenReturn(Optional.of(d));
        when(seccionRepository.existsByDocenteIdAndPeriodoEstado(5L, EstadoPeriodo.ABIERTO)).thenReturn(false);
        when(docenteRepository.save(any(Docente.class))).thenAnswer(inv -> inv.getArgument(0));

        DocenteResponse res = docenteService.cambiarEstado(5L, false);

        assertFalse(res.activo());
        assertFalse(u.estaActivo());
    }

    @Test
    @DisplayName("Lanzar RecursoNoEncontradoException cuando el docente no existe")
    void docenteNoEncontradoLanza404() {
        when(docenteRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> docenteService.cambiarEstado(404L, false));
    }
}
