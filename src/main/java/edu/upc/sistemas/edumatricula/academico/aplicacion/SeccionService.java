package edu.upc.sistemas.edumatricula.academico.aplicacion;

import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.academico.dominio.*;
import edu.upc.sistemas.edumatricula.academico.infraestructura.CursoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.DocenteRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.BloqueHorarioDTO;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.SeccionRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.SeccionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SeccionService {

    private final SeccionRepository seccionRepository;
    private final PeriodoAcademicoRepository periodoRepository;
    private final CursoRepository cursoRepository;
    private final DocenteRepository docenteRepository;

    @Transactional(readOnly = true)
    public List<SeccionResponse> listar(Long periodoId) {
        List<Seccion> secciones = periodoId == null
                ? seccionRepository.findAllByOrderByIdAsc()
                : seccionRepository.findByPeriodoIdOrderByIdAsc(periodoId);
        return secciones.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SeccionResponse> listarDelDocente(String correo) {
        return seccionRepository.findByDocenteUsuarioCorreoIgnoreCaseOrderByIdAsc(correo).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SeccionResponse registrar(SeccionRequest req) {
        String codigo = req.codigo().trim().toUpperCase();
        if (seccionRepository.existsByPeriodoIdAndCodigoIgnoreCase(req.periodoId(), codigo)) {
            throw new RecursoDuplicadoException("Ya existe la sección " + codigo + " en el periodo");
        }

        Seccion seccion = new Seccion();
        completar(seccion, req, codigo);
        return toResponse(seccionRepository.save(seccion));
    }

    @Transactional
    public SeccionResponse actualizar(Long id, SeccionRequest req) {
        Seccion seccion = seccionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Sección no encontrada con id: " + id));

        String codigo = req.codigo().trim().toUpperCase();
        if (seccionRepository.existsByPeriodoIdAndCodigoIgnoreCaseAndIdNot(req.periodoId(), codigo, id)) {
            throw new RecursoDuplicadoException("Ya existe la sección " + codigo + " en el periodo");
        }

        completar(seccion, req, codigo);
        return toResponse(seccionRepository.save(seccion));
    }

    private void completar(Seccion seccion, SeccionRequest req, String codigo) {
        PeriodoAcademico periodo = periodoRepository.findById(req.periodoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Periodo no encontrado con id: " + req.periodoId()));
        if (periodo.getEstado() == EstadoPeriodo.CERRADO) {
            throw new ReglaNegocioException("El periodo " + periodo.getCodigo() + " está cerrado");
        }

        Curso curso = cursoRepository.findById(req.cursoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Curso no encontrado con id: " + req.cursoId()));
        if (!Boolean.TRUE.equals(curso.getActivo())) {
            throw new ReglaNegocioException("El curso " + curso.getCodigo() + " está inactivo");
        }

        Docente docente = docenteRepository.findById(req.docenteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Docente no encontrado con id: " + req.docenteId()));
        if (!docente.getUsuario().estaActivo()) {
            throw new ReglaNegocioException("El docente " + nombreDe(docente) + " está inactivo");
        }

        List<BloqueHorario> horarios = req.horarios().stream().map(this::toBloque).toList();
        validarHorarios(horarios);

        seccion.setPeriodo(periodo);
        seccion.setCurso(curso);
        seccion.setDocente(docente);
        seccion.setCodigo(codigo);
        seccion.setVacantes(req.vacantes());
        seccion.setAula(req.aula() == null || req.aula().isBlank() ? null : req.aula().trim());
        seccion.reemplazarHorarios(horarios);

        validarCruceDelDocente(seccion);
    }

    private void validarHorarios(List<BloqueHorario> horarios) {
        for (int i = 0; i < horarios.size(); i++) {
            BloqueHorario bloque = horarios.get(i);
            if (!bloque.getHoraFin().isAfter(bloque.getHoraInicio())) {
                throw new ReglaNegocioException("La hora de fin debe ser posterior a la de inicio");
            }
            for (int j = i + 1; j < horarios.size(); j++) {
                if (bloque.seCruzaCon(horarios.get(j))) {
                    throw new ReglaNegocioException("Los bloques horarios de la sección se cruzan entre sí");
                }
            }
        }
    }

    private void validarCruceDelDocente(Seccion seccion) {
        seccionRepository.findByDocenteIdAndPeriodoId(seccion.getDocente().getId(), seccion.getPeriodo().getId())
                .stream()
                .filter(otra -> !Objects.equals(otra.getId(), seccion.getId()))
                .filter(seccion::seCruzaCon)
                .findFirst()
                .ifPresent(otra -> {
                    throw new ReglaNegocioException("El docente ya tiene la sección " + otra.getCodigo()
                            + " en ese horario");
                });
    }

    private BloqueHorario toBloque(BloqueHorarioDTO dto) {
        return BloqueHorario.builder()
                .diaSemana(dto.diaSemana())
                .horaInicio(dto.horaInicio())
                .horaFin(dto.horaFin())
                .build();
    }

    private String nombreDe(Docente d) {
        return d.getNombres() + " " + d.getApellidos();
    }

    private SeccionResponse toResponse(Seccion s) {
        List<BloqueHorarioDTO> horarios = s.getHorarios().stream()
                .map(b -> new BloqueHorarioDTO(b.getDiaSemana(), b.getHoraInicio(), b.getHoraFin()))
                .toList();
        return new SeccionResponse(
                s.getId(),
                s.getCodigo(),
                s.getPeriodo().getId(),
                s.getPeriodo().getCodigo(),
                s.getCurso().getId(),
                s.getCurso().getCodigo(),
                s.getCurso().getNombre(),
                s.getCurso().getCreditos(),
                s.getDocente().getId(),
                nombreDe(s.getDocente()),
                s.getVacantes(),
                s.getAula(),
                horarios
        );
    }
}
