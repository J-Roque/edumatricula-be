package edu.upc.sistemas.edumatricula.matricula.aplicacion;

import edu.upc.sistemas.edumatricula.academico.dominio.*;
import edu.upc.sistemas.edumatricula.academico.infraestructura.EstudianteRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.BloqueHorarioDTO;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.MatriculaResponse;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.OfertaSeccionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatriculaService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MatriculaRepository matriculaRepository;
    private final SeccionRepository seccionRepository;
    private final PeriodoAcademicoRepository periodoRepository;
    private final EstudianteRepository estudianteRepository;
    private final CursosAprobados cursosAprobados;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public List<OfertaSeccionResponse> oferta(Long periodoId, String correo) {
        if (!periodoRepository.existsById(periodoId)) {
            throw new RecursoNoEncontradoException("Periodo no encontrado con id: " + periodoId);
        }
        Estudiante estudiante = buscarEstudiante(correo);

        Map<Long, Long> ocupadas = new HashMap<>();
        matriculaRepository.contarPorSeccion(periodoId, EstadoMatricula.ACTIVA)
                .forEach(fila -> ocupadas.put((Long) fila[0], (Long) fila[1]));
        Set<Long> propias = matriculaRepository
                .findByEstudianteIdAndSeccionPeriodoIdAndEstado(estudiante.getId(), periodoId, EstadoMatricula.ACTIVA)
                .stream().map(m -> m.getSeccion().getId()).collect(Collectors.toSet());

        return seccionRepository.findByPeriodoIdOrderByIdAsc(periodoId).stream()
                .map(s -> toOferta(s, ocupadas.getOrDefault(s.getId(), 0L), propias.contains(s.getId())))
                .toList();
    }

    @Transactional
    public List<MatriculaResponse> matricular(String correo, List<Long> seccionIds) {
        Estudiante estudiante = buscarEstudiante(correo);
        if (!estudiante.getUsuario().estaActivo()) {
            throw new ReglaNegocioException("Su cuenta está desactivada. Comuníquese con Secretaría Académica");
        }

        List<Seccion> elegidas = seccionIds.stream().distinct()
                .map(id -> seccionRepository.findConBloqueoById(id)
                        .orElseThrow(() -> new RecursoNoEncontradoException("Sección no encontrada con id: " + id)))
                .toList();

        PeriodoAcademico periodo = elegidas.get(0).getPeriodo();
        if (elegidas.stream().anyMatch(s -> !s.getPeriodo().getId().equals(periodo.getId()))) {
            throw new ReglaNegocioException("Todas las secciones deben ser del mismo periodo");
        }
        validarFechas(periodo);

        List<Seccion> yaMatriculadas = matriculaRepository
                .findByEstudianteIdAndSeccionPeriodoIdAndEstado(estudiante.getId(), periodo.getId(), EstadoMatricula.ACTIVA)
                .stream().map(Matricula::getSeccion).toList();
        Set<Long> aprobados = cursosAprobados.deEstudiante(estudiante.getId());

        List<Seccion> aceptadas = new ArrayList<>();
        for (Seccion seccion : elegidas) {
            validarSeccion(estudiante, seccion, yaMatriculadas, aceptadas, aprobados);
            aceptadas.add(seccion);
        }
        validarCreditos(periodo, yaMatriculadas, aceptadas);

        LocalDateTime ahora = LocalDateTime.now(reloj);
        return aceptadas.stream()
                .map(s -> matriculaRepository.save(Matricula.builder().estudiante(estudiante).seccion(s).fecha(ahora).build()))
                .map(this::toResponse)
                .toList();
    }

    private void validarFechas(PeriodoAcademico periodo) {
        LocalDate hoy = LocalDate.now(reloj);
        if (periodo.getEstado() != EstadoPeriodo.ABIERTO
                || hoy.isBefore(periodo.getInicioMatricula())
                || hoy.isAfter(periodo.getFinMatricula())) {
            throw new ReglaNegocioException("La matrícula del periodo " + periodo.getCodigo() + " es del "
                    + periodo.getInicioMatricula().format(FORMATO_FECHA) + " al "
                    + periodo.getFinMatricula().format(FORMATO_FECHA));
        }
    }

    private void validarSeccion(Estudiante estudiante, Seccion seccion, List<Seccion> yaMatriculadas,
                                List<Seccion> aceptadas, Set<Long> aprobados) {
        if (matriculaRepository.existsByEstudianteIdAndSeccionId(estudiante.getId(), seccion.getId())) {
            throw new RecursoDuplicadoException("Ya tiene una matrícula en la sección " + seccion.getCodigo());
        }

        List<Seccion> elegidas = new ArrayList<>(yaMatriculadas);
        elegidas.addAll(aceptadas);
        Curso curso = seccion.getCurso();
        if (elegidas.stream().anyMatch(s -> s.getCurso().getId().equals(curso.getId()))) {
            throw new ReglaNegocioException("Ya está matriculado en el curso " + curso.getNombre());
        }

        long ocupadas = matriculaRepository.countBySeccionIdAndEstado(seccion.getId(), EstadoMatricula.ACTIVA);
        if (ocupadas >= seccion.getVacantes()) {
            throw new ReglaNegocioException("Sección sin vacantes: " + seccion.getCodigo());
        }

        List<String> faltantes = curso.getPrerrequisitos().stream()
                .filter(p -> !aprobados.contains(p.getId()))
                .map(p -> p.getNombre() + " (" + p.getCodigo() + ")")
                .sorted()
                .toList();
        if (!faltantes.isEmpty()) {
            throw new ReglaNegocioException("Para llevar " + curso.getNombre() + " le falta aprobar "
                    + String.join(", ", faltantes));
        }

        elegidas.stream()
                .filter(seccion::seCruzaCon)
                .findFirst()
                .ifPresent(otra -> {
                    throw new ReglaNegocioException("La sección " + seccion.getCodigo() + " se cruza con "
                            + otra.getCurso().getNombre() + " (sección " + otra.getCodigo() + ")");
                });
    }

    private void validarCreditos(PeriodoAcademico periodo, List<Seccion> yaMatriculadas, List<Seccion> aceptadas) {
        int total = yaMatriculadas.stream().mapToInt(s -> s.getCurso().getCreditos()).sum()
                + aceptadas.stream().mapToInt(s -> s.getCurso().getCreditos()).sum();
        if (total > periodo.getMaxCreditos()) {
            throw new ReglaNegocioException("Llevaría " + total + " créditos y el límite del periodo es "
                    + periodo.getMaxCreditos());
        }
    }

    private Estudiante buscarEstudiante(String correo) {
        return estudianteRepository.findByUsuarioCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No hay un estudiante registrado con el correo " + correo));
    }

    private OfertaSeccionResponse toOferta(Seccion s, long ocupadas, boolean matriculado) {
        Curso curso = s.getCurso();
        return new OfertaSeccionResponse(
                s.getId(),
                s.getCodigo(),
                curso.getId(),
                curso.getCodigo(),
                curso.getNombre(),
                curso.getCreditos(),
                s.getDocente().getNombres() + " " + s.getDocente().getApellidos(),
                s.getAula(),
                s.getVacantes(),
                (int) Math.max(0, s.getVacantes() - ocupadas),
                curso.getPrerrequisitos().stream().map(Curso::getCodigo).sorted().toList(),
                s.getHorarios().stream()
                        .map(b -> new BloqueHorarioDTO(b.getDiaSemana(), b.getHoraInicio(), b.getHoraFin()))
                        .toList(),
                matriculado
        );
    }

    private MatriculaResponse toResponse(Matricula m) {
        Seccion s = m.getSeccion();
        return new MatriculaResponse(m.getId(), s.getId(), s.getCodigo(), s.getCurso().getCodigo(),
                s.getCurso().getNombre(), s.getCurso().getCreditos(), m.getFecha(), m.getEstado());
    }
}
