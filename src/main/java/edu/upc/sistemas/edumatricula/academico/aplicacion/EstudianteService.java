package edu.upc.sistemas.edumatricula.academico.aplicacion;
import edu.upc.sistemas.edumatricula.academico.dominio.*;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.*;
import edu.upc.sistemas.edumatricula.evaluacion.aplicacion.PromedioService;
import edu.upc.sistemas.edumatricula.evaluacion.aplicacion.ResultadoPromedio;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Nota;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.EvaluacionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.NotaRepository;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.CursoNotasResponse;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.EstudianteNotasResponse;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.NotaEvaluacionDTO;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.academico.infraestructura.EstudianteRepository;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EstudianteService {

    private final EstudianteRepository estudianteRepository;
    private final UsuarioRepository usuarioRepository;
    private final MatriculaRepository matriculaRepository;
    private final PasswordEncoder passwordEncoder;
    private final EvaluacionRepository evaluacionRepository;
    private final NotaRepository notaRepository;
    private final PromedioService promedioService;

    @Transactional(readOnly = true)
    public List<EstudianteResponse> listarTodos() {
        return estudianteRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EstudianteResponse registrar(EstudianteRequest req) {
        if (estudianteRepository.existsByDni(req.dni())) {
            throw new RecursoDuplicadoException("Ya existe un estudiante registrado con el DNI " + req.dni());
        }
        if (usuarioRepository.existsByCorreo(req.correo())) {
            throw new RecursoDuplicadoException("El correo " + req.correo() + " ya se encuentra registrado");
        }

        String rawPassword = (req.passwordInicial() != null && !req.passwordInicial().isBlank())
                ? req.passwordInicial()
                : "Est" + req.dni() + "!";

        Usuario usuario = Usuario.builder()
                .correo(req.correo().trim().toLowerCase())
                .contrasenaCifrada(passwordEncoder.encode(rawPassword))
                .rol(Rol.ESTUDIANTE)
                .activo(true)
                .build();
        usuarioRepository.save(usuario);

        Estudiante estudiante = Estudiante.builder()
                .usuario(usuario)
                .codigo(generarCodigoUnico())
                .nombres(req.nombres().trim())
                .apellidos(req.apellidos().trim())
                .dni(req.dni().trim())
                .carrera(req.carrera().trim())
                .build();

        return toResponse(estudianteRepository.save(estudiante));
    }

    @Transactional
    public EstudianteResponse actualizar(Long id, EstudianteRequest req) {
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado con id: " + id));

        if (estudianteRepository.existsByDniAndIdNot(req.dni(), id)) {
            throw new RecursoDuplicadoException("El DNI " + req.dni() + " pertenece a otro estudiante");
        }

        estudiante.setNombres(req.nombres().trim());
        estudiante.setApellidos(req.apellidos().trim());
        estudiante.setDni(req.dni().trim());
        estudiante.setCarrera(req.carrera().trim());

        if (!estudiante.getUsuario().getCorreo().equalsIgnoreCase(req.correo())) {
            if (usuarioRepository.existsByCorreo(req.correo())) {
                throw new RecursoDuplicadoException("El correo " + req.correo() + " ya está en uso");
            }
            estudiante.getUsuario().setCorreo(req.correo().trim().toLowerCase());
        }

        return toResponse(estudianteRepository.save(estudiante));
    }

    @Transactional
    public EstudianteResponse cambiarEstado(Long id, boolean activo) {
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado con id: " + id));

        estudiante.getUsuario().setActivo(activo);
        return toResponse(estudianteRepository.save(estudiante));
    }

    private String generarCodigoUnico() {
        return Year.now().getValue() + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
    @Transactional(readOnly = true)
    public HorarioEstudianteResponse obtenerMiHorario(String emailAutenticado) {
        Estudiante estudiante = estudianteRepository.findByUsuarioCorreoIgnoreCase(emailAutenticado)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado"));

        List<Matricula> matriculas = matriculaRepository.findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(
                estudiante.getId(),
                EstadoMatricula.ACTIVA,
                EstadoPeriodo.ABIERTO
        );

        String codigoPeriodo = matriculas.isEmpty()
                ? ""
                : matriculas.get(0).getSeccion().getPeriodo().getCodigo();

        List<CursoHorarioDTO> cursos = matriculas.stream().map(m -> {
            Seccion seccion = m.getSeccion();
            Curso curso = seccion.getCurso();
            Docente docente = seccion.getDocente();

            List<BloqueHorarioDTO> bloques = seccion.getHorarios().stream()
                    .map(b -> new BloqueHorarioDTO(b.getDiaSemana(), b.getHoraInicio(), b.getHoraFin()))
                    .toList();

            return new CursoHorarioDTO(
                    curso.getCodigo(),
                    curso.getNombre(),
                    curso.getCreditos(),
                    seccion.getCodigo(),
                    seccion.getAula(),
                    docente.getNombres() + " " + docente.getApellidos(),
                    bloques
            );
        }).toList();

        int totalCreditos = cursos.stream()
                .mapToInt(CursoHorarioDTO::creditos)
                .sum();

        return new HorarioEstudianteResponse(
                estudiante.getCodigo(),
                estudiante.getNombres() + " " + estudiante.getApellidos(),
                estudiante.getDni(),
                estudiante.getCarrera(),
                codigoPeriodo,
                totalCreditos,
                cursos
        );
    }
    @Transactional(readOnly = true)
    public EstudianteNotasResponse obtenerMisNotas(String emailAutenticado) {
        Estudiante estudiante = estudianteRepository.findByUsuarioCorreoIgnoreCase(emailAutenticado)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado"));

        List<Matricula> matriculas = matriculaRepository.findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(
                estudiante.getId(),
                EstadoMatricula.ACTIVA,
                EstadoPeriodo.ABIERTO
        );

        String periodoCodigo = matriculas.isEmpty()
                ? ""
                : matriculas.get(0).getSeccion().getPeriodo().getCodigo();

        List<CursoNotasResponse> cursos = matriculas.stream().map(matricula -> {
            var seccion = matricula.getSeccion();
            var curso = seccion.getCurso();

            // Ordenadas por ID igual que en NotaService.consultarNotas()
            List<Evaluacion> evaluaciones = evaluacionRepository.findBySeccion_Id(seccion.getId())
                    .stream()
                    .sorted(Comparator.comparing(Evaluacion::getId))
                    .toList();

            List<Nota> notas = notaRepository.findByMatricula_Id(matricula.getId());

            Map<Long, BigDecimal> notasPorEvaluacion = notas.stream()
                    .collect(Collectors.toMap(
                            n -> n.getEvaluacion().getId(),
                            Nota::getValor
                    ));

            List<NotaEvaluacionDTO> items = evaluaciones.stream()
                    .map(ev -> new NotaEvaluacionDTO(
                            ev.getId(),
                            ev.getNombre(),
                            ev.getPeso(),
                            notasPorEvaluacion.get(ev.getId())
                    ))
                    .toList();

            // Reutiliza directamente tu PromedioService (HU09)
            ResultadoPromedio resultado = promedioService.calcular(evaluaciones, notas);

            return new CursoNotasResponse(
                    matricula.getId(),
                    curso.getCodigo(),
                    curso.getNombre(),
                    curso.getCreditos(),
                    seccion.getCodigo(),
                    items,
                    resultado.promedioPonderado(),
                    resultado.promedio(),
                    resultado.condicion()
            );
        }).toList();

        return new EstudianteNotasResponse(
                estudiante.getCodigo(),
                estudiante.getNombres() + " " + estudiante.getApellidos(),
                periodoCodigo,
                cursos
        );
    }

    private EstudianteResponse toResponse(Estudiante e) {
        return new EstudianteResponse(
                e.getId(),
                e.getCodigo(),
                e.getNombres(),
                e.getApellidos(),
                e.getDni(),
                e.getUsuario().getCorreo(),
                e.getCarrera(),
                e.getUsuario().estaActivo()
        );
    }
}