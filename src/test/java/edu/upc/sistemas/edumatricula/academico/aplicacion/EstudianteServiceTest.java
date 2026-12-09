package edu.upc.sistemas.edumatricula.academico.aplicacion;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.EstudianteRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.EstudianteResponse;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.HorarioEstudianteResponse;
import edu.upc.sistemas.edumatricula.academico.dominio.*;
import edu.upc.sistemas.edumatricula.academico.infraestructura.EstudianteRepository;
import edu.upc.sistemas.edumatricula.evaluacion.aplicacion.PromedioService;
import edu.upc.sistemas.edumatricula.evaluacion.aplicacion.ResultadoPromedio;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.CondicionAcademica;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Nota;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.EvaluacionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.NotaRepository;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.EstudianteNotasResponse;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstudianteServiceTest {

    @Mock
    private EstudianteRepository estudianteRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MatriculaRepository matriculaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EvaluacionRepository evaluacionRepository;

    @Mock
    private NotaRepository notaRepository;

    @Mock
    private PromedioService promedioService;

    @InjectMocks
    private EstudianteService estudianteService;

    @Test
    @DisplayName("Debe registrar estudiante activo con código único y rol ESTUDIANTE")
    void registrarEstudianteNuevoExitoso() {
        EstudianteRequest request = new EstudianteRequest(
                "Camila", "Villafuerte", "71234567", "camila@computron.edu.pe", "Gastronomía", "Clave2026!"
        );

        when(estudianteRepository.existsByDni("71234567")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("camila@computron.edu.pe")).thenReturn(false);
        when(passwordEncoder.encode("Clave2026!")).thenReturn("hash_bcrypt");
        when(estudianteRepository.save(any(Estudiante.class))).thenAnswer(inv -> {
            Estudiante e = inv.getArgument(0);
            e.setId(1L);
            return e;
        });

        EstudianteResponse response = estudianteService.registrar(request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertNotNull(response.codigo());
        assertEquals("71234567", response.dni());
        assertTrue(response.activo());

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        assertEquals(Rol.ESTUDIANTE, usuarioCaptor.getValue().getRol());
        assertTrue(usuarioCaptor.getValue().estaActivo());
        assertEquals("hash_bcrypt", usuarioCaptor.getValue().getContrasenaCifrada());
    }

    @Test
    @DisplayName("Debe generar contraseña por defecto cuando passwordInicial es nulo o vacío")
    void registrarEstudianteConPasswordPorDefecto() {
        EstudianteRequest request = new EstudianteRequest(
                "Ana", "Torres", "76543210", "ana@computron.edu.pe", "Contabilidad", "   "
        );

        when(estudianteRepository.existsByDni("76543210")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("ana@computron.edu.pe")).thenReturn(false);
        when(passwordEncoder.encode("Est76543210!")).thenReturn("hash_default");
        when(estudianteRepository.save(any(Estudiante.class))).thenAnswer(inv -> inv.getArgument(0));

        EstudianteResponse response = estudianteService.registrar(request);

        assertEquals("ana@computron.edu.pe", response.correo());
        verify(passwordEncoder).encode("Est76543210!");
    }

    @Test
    @DisplayName("Debe rechazar registro si el DNI ya existe")
    void registrarEstudianteConDniRepetidoLanzaExcepcion() {
        EstudianteRequest request = new EstudianteRequest(
                "Luis", "Pérez", "71234567", "luis@computron.edu.pe", "Gestión Administrativa", null
        );

        when(estudianteRepository.existsByDni("71234567")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> estudianteService.registrar(request));
        verify(usuarioRepository, never()).save(any());
        verify(estudianteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe rechazar registro si el correo ya existe")
    void registrarEstudianteConEmailRepetidoLanzaExcepcion() {
        EstudianteRequest request = new EstudianteRequest(
                "Luis", "Pérez", "79999999", "repetido@computron.edu.pe", "Gestión Administrativa", null
        );

        when(estudianteRepository.existsByDni("79999999")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("repetido@computron.edu.pe")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> estudianteService.registrar(request));
        verify(estudianteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Listar todos los estudiantes")
    void listarTodosLosEstudiantes() {
        Usuario u = Usuario.builder().correo("est@computron.edu.pe").rol(Rol.ESTUDIANTE).activo(true).build();
        Estudiante e = Estudiante.builder().id(1L).codigo("2026ABC").nombres("Juan").apellidos("Díaz")
                .dni("70000001").carrera("Contabilidad").usuario(u).build();

        when(estudianteRepository.findAll()).thenReturn(List.of(e));

        List<EstudianteResponse> lista = estudianteService.listarTodos();

        assertEquals(1, lista.size());
        assertEquals("2026ABC", lista.get(0).codigo());
    }

    @Test
    @DisplayName("Actualizar estudiante existente correctamente")
    void actualizarEstudianteExitoso() {
        Usuario u = Usuario.builder().correo("viejo@computron.edu.pe").rol(Rol.ESTUDIANTE).activo(true).build();
        Estudiante existente = Estudiante.builder().id(1L).codigo("2026ABC").nombres("Juan").apellidos("Díaz")
                .dni("70000001").carrera("Contabilidad").usuario(u).build();

        EstudianteRequest req = new EstudianteRequest(
                "Juan Carlos", "Díaz", "70000001", "nuevo@computron.edu.pe", "Gastronomía", null
        );

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(estudianteRepository.existsByDniAndIdNot("70000001", 1L)).thenReturn(false);
        when(usuarioRepository.existsByCorreo("nuevo@computron.edu.pe")).thenReturn(false);
        when(estudianteRepository.save(any(Estudiante.class))).thenAnswer(inv -> inv.getArgument(0));

        EstudianteResponse res = estudianteService.actualizar(1L, req);

        assertEquals("Juan Carlos", res.nombres());
        assertEquals("nuevo@computron.edu.pe", res.correo());
        assertEquals("Gastronomía", res.carrera());
    }

    @Test
    @DisplayName("Actualizar estudiante lanza excepciones si no existe o si DNI/correo pertenecen a otro")
    void actualizarEstudianteValidacionesError() {
        EstudianteRequest req = new EstudianteRequest("A", "B", "70000002", "otro@computron.edu.pe", "C", null);
        when(estudianteRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> estudianteService.actualizar(99L, req));

        Usuario u = Usuario.builder().correo("actual@computron.edu.pe").rol(Rol.ESTUDIANTE).activo(true).build();
        Estudiante existente = Estudiante.builder().id(1L).dni("70000001").usuario(u).build();
        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(estudianteRepository.existsByDniAndIdNot("70000002", 1L)).thenReturn(true);
        assertThrows(RecursoDuplicadoException.class, () -> estudianteService.actualizar(1L, req));

        when(estudianteRepository.existsByDniAndIdNot("70000002", 1L)).thenReturn(false);
        when(usuarioRepository.existsByCorreo("otro@computron.edu.pe")).thenReturn(true);
        assertThrows(RecursoDuplicadoException.class, () -> estudianteService.actualizar(1L, req));
    }

    @Test
    @DisplayName("Desactivar estudiante deshabilita su usuario y conserva su registro")
    void cambiarEstadoEstudiante() {
        Usuario u = Usuario.builder().correo("est@computron.edu.pe").rol(Rol.ESTUDIANTE).activo(true).build();
        Estudiante e = Estudiante.builder().id(1L).codigo("2026ABC").nombres("Juan").apellidos("Díaz")
                .dni("70000001").carrera("Contabilidad").usuario(u).build();

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(e));
        when(estudianteRepository.save(any(Estudiante.class))).thenAnswer(inv -> inv.getArgument(0));

        EstudianteResponse res = estudianteService.cambiarEstado(1L, false);

        assertFalse(res.activo());
        assertFalse(u.estaActivo());
    }

    @Test
    @DisplayName("Obtener horario activo y total de créditos del estudiante autenticado")
    void obtenerMiHorarioConMatriculasActivas() {
        Usuario uEst = Usuario.builder().correo("camila@computron.edu.pe").activo(true).build();
        Estudiante est = Estudiante.builder().id(10L).codigo("2026001").nombres("Camila")
                .apellidos("Villafuerte").dni("71234567").carrera("Gastronomía").usuario(uEst).build();

        PeriodoAcademico periodo = PeriodoAcademico.builder().id(1L).codigo("2026-II").estado(EstadoPeriodo.ABIERTO).build();
        Curso curso = Curso.builder().id(5L).codigo("CON101").nombre("Contabilidad I").creditos(4).build();
        Docente docente = Docente.builder().id(3L).nombres("Milton").apellidos("Malca").build();

        Seccion seccion = Seccion.builder()
                .id(20L).codigo("S01").aula("A-201").curso(curso).periodo(periodo).docente(docente)
                .build();
        BloqueHorario bloque = BloqueHorario.builder()
                .diaSemana(DiaSemana.LUNES).horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(10, 0)).seccion(seccion)
                .build();
        seccion.reemplazarHorarios(List.of(bloque));

        Matricula matricula = Matricula.builder().id(100L).estudiante(est).seccion(seccion).estado(EstadoMatricula.ACTIVA).build();

        when(estudianteRepository.findByUsuarioCorreoIgnoreCase("camila@computron.edu.pe")).thenReturn(Optional.of(est));
        when(matriculaRepository.findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(10L, EstadoMatricula.ACTIVA, EstadoPeriodo.ABIERTO))
                .thenReturn(List.of(matricula));

        HorarioEstudianteResponse horario = estudianteService.obtenerMiHorario("camila@computron.edu.pe");

        assertEquals("2026001", horario.codigoEstudiante());
        assertEquals("2026-II", horario.periodo());
        assertEquals(4, horario.totalCreditos());
        assertEquals(1, horario.cursos().size());
        assertEquals("Contabilidad I", horario.cursos().get(0).nombreCurso());
        assertEquals(1, horario.cursos().get(0).horarios().size());
    }

    @Test
    @DisplayName("Obtener horario vacío cuando no tiene matrículas activas")
    void obtenerMiHorarioSinMatriculas() {
        Usuario uEst = Usuario.builder().correo("nuevo@computron.edu.pe").activo(true).build();
        Estudiante est = Estudiante.builder().id(11L).codigo("2026002").nombres("Ana")
                .apellidos("Ruiz").dni("72222222").carrera("Open Software").usuario(uEst).build();

        when(estudianteRepository.findByUsuarioCorreoIgnoreCase("nuevo@computron.edu.pe")).thenReturn(Optional.of(est));
        when(matriculaRepository.findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(11L, EstadoMatricula.ACTIVA, EstadoPeriodo.ABIERTO))
                .thenReturn(List.of());

        HorarioEstudianteResponse horario = estudianteService.obtenerMiHorario("nuevo@computron.edu.pe");

        assertEquals("", horario.periodo());
        assertEquals(0, horario.totalCreditos());
        assertTrue(horario.cursos().isEmpty());
    }

    @Test
    @DisplayName("Retornar las notas por evaluación, el promedio y la condición APROBADO del estudiante")
    void obtenerMisNotasCursoAprobado() {
        Usuario uEst = Usuario.builder().correo("camila@computron.edu.pe").activo(true).build();
        Estudiante est = Estudiante.builder()
                .id(10L).codigo("2026001").nombres("Camila").apellidos("Villafuerte")
                .dni("71234567").carrera("Ingeniería").usuario(uEst).build();

        PeriodoAcademico periodo = PeriodoAcademico.builder()
                .id(1L).codigo("2026-II").estado(EstadoPeriodo.ABIERTO).build();
        Curso curso = Curso.builder()
                .id(5L).codigo("CON101").nombre("Contabilidad I").creditos(4).build();
        Docente docente = Docente.builder()
                .id(3L).nombres("Milton").apellidos("Malca").build();
        Seccion seccion = Seccion.builder()
                .id(20L).codigo("S01").curso(curso).periodo(periodo).docente(docente).build();

        Matricula matricula = Matricula.builder()
                .id(100L).estudiante(est).seccion(seccion).estado(EstadoMatricula.ACTIVA).build();

        Evaluacion pc1 = Evaluacion.builder().id(1L).seccion(seccion).nombre("PC1").peso(new BigDecimal("30.00")).build();
        Evaluacion pc2 = Evaluacion.builder().id(2L).seccion(seccion).nombre("PC2").peso(new BigDecimal("30.00")).build();
        Evaluacion ef = Evaluacion.builder().id(3L).seccion(seccion).nombre("EF").peso(new BigDecimal("40.00")).build();

        Nota n1 = Nota.builder().id(11L).matricula(matricula).evaluacion(pc1).valor(new BigDecimal("12.00")).build();
        Nota n2 = Nota.builder().id(12L).matricula(matricula).evaluacion(pc2).valor(new BigDecimal("14.00")).build();
        Nota n3 = Nota.builder().id(13L).matricula(matricula).evaluacion(ef).valor(new BigDecimal("16.00")).build();

        when(estudianteRepository.findByUsuarioCorreoIgnoreCase("camila@computron.edu.pe"))
                .thenReturn(Optional.of(est));
        when(matriculaRepository.findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(
                10L, EstadoMatricula.ACTIVA, EstadoPeriodo.ABIERTO))
                .thenReturn(List.of(matricula));
        when(evaluacionRepository.findBySeccion_Id(20L)).thenReturn(List.of(pc1, pc2, ef));
        when(notaRepository.findByMatricula_Id(100L)).thenReturn(List.of(n1, n2, n3));
        when(promedioService.calcular(List.of(pc1, pc2, ef), List.of(n1, n2, n3)))
                .thenReturn(new ResultadoPromedio(new BigDecimal("14.20"), 14, CondicionAcademica.APROBADO));

        EstudianteNotasResponse response = estudianteService.obtenerMisNotas("camila@computron.edu.pe");

        assertEquals("2026001", response.codigoEstudiante());
        assertEquals("2026-II", response.periodo());
        assertEquals(1, response.cursos().size());

        var cursoNotas = response.cursos().getFirst();
        assertEquals("CON101", cursoNotas.codigoCurso());
        assertEquals(3, cursoNotas.evaluaciones().size());
        assertEquals(14, cursoNotas.promedio());
        assertEquals(CondicionAcademica.APROBADO, cursoNotas.condicion());
    }

    @Test
    @DisplayName("CA10.1 - Debe mostrar evaluación pendiente (valor null) y condición EN_CURSO cuando falta una nota")
    void obtenerMisNotasConEvaluacionPendienteEnCurso() {
        Usuario uEst = Usuario.builder().correo("camila@computron.edu.pe").activo(true).build();
        Estudiante est = Estudiante.builder()
                .id(10L).codigo("2026001").nombres("Camila").apellidos("Villafuerte").usuario(uEst).build();

        PeriodoAcademico periodo = PeriodoAcademico.builder()
                .id(1L).codigo("2026-II").estado(EstadoPeriodo.ABIERTO).build();
        Curso curso = Curso.builder()
                .id(5L).codigo("MAT101").nombre("Matemática I").creditos(4).build();
        Docente docente = Docente.builder()
                .id(3L).nombres("Milton").apellidos("Malca").build();
        Seccion seccion = Seccion.builder()
                .id(21L).codigo("S01").curso(curso).periodo(periodo).docente(docente).build();

        Matricula matricula = Matricula.builder()
                .id(101L).estudiante(est).seccion(seccion).estado(EstadoMatricula.ACTIVA).build();

        Evaluacion pc1 = Evaluacion.builder().id(1L).seccion(seccion).nombre("PC1").peso(new BigDecimal("50.00")).build();
        Evaluacion ef = Evaluacion.builder().id(2L).seccion(seccion).nombre("EF").peso(new BigDecimal("50.00")).build();
        Nota n1 = Nota.builder().id(11L).matricula(matricula).evaluacion(pc1).valor(new BigDecimal("15.00")).build();

        when(estudianteRepository.findByUsuarioCorreoIgnoreCase("camila@computron.edu.pe"))
                .thenReturn(Optional.of(est));
        when(matriculaRepository.findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(
                10L, EstadoMatricula.ACTIVA, EstadoPeriodo.ABIERTO))
                .thenReturn(List.of(matricula));
        when(evaluacionRepository.findBySeccion_Id(21L)).thenReturn(List.of(pc1, ef));
        when(notaRepository.findByMatricula_Id(101L)).thenReturn(List.of(n1));
        when(promedioService.calcular(List.of(pc1, ef), List.of(n1)))
                .thenReturn(new ResultadoPromedio(null, null, CondicionAcademica.EN_CURSO));

        EstudianteNotasResponse response = estudianteService.obtenerMisNotas("camila@computron.edu.pe");

        var cursoNotas = response.cursos().getFirst();
        assertNull(cursoNotas.promedio());
        assertEquals(CondicionAcademica.EN_CURSO, cursoNotas.condicion());
        assertEquals(new BigDecimal("15.00"), cursoNotas.evaluaciones().get(0).valor());
        assertNull(cursoNotas.evaluaciones().get(1).valor());
    }

    @Test
    @DisplayName("HU10 - Debe retornar lista de cursos vacía cuando el estudiante no tiene matrículas activas")
    void obtenerMisNotasSinMatriculas() {
        Usuario uEst = Usuario.builder().correo("nuevo@computron.edu.pe").activo(true).build();
        Estudiante est = Estudiante.builder()
                .id(12L).codigo("2026099").nombres("Ana").apellidos("Ruiz").usuario(uEst).build();

        when(estudianteRepository.findByUsuarioCorreoIgnoreCase("nuevo@computron.edu.pe"))
                .thenReturn(Optional.of(est));
        when(matriculaRepository.findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(
                12L, EstadoMatricula.ACTIVA, EstadoPeriodo.ABIERTO))
                .thenReturn(List.of());

        EstudianteNotasResponse response = estudianteService.obtenerMisNotas("nuevo@computron.edu.pe");

        assertEquals("", response.periodo());
        assertTrue(response.cursos().isEmpty());
    }
}