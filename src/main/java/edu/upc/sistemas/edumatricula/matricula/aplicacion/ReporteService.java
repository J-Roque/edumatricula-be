package edu.upc.sistemas.edumatricula.matricula.aplicacion;

import edu.upc.sistemas.edumatricula.academico.dominio.Docente;
import edu.upc.sistemas.edumatricula.academico.dominio.PeriodoAcademico;
import edu.upc.sistemas.edumatricula.academico.dominio.Seccion;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.ReporteMatriculadosResponse;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.SeccionReporteResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReporteService {

    private static final String CABECERA_CSV =
            "Periodo,Sección,Código del curso,Curso,Docente,Aula,Vacantes,Matriculados,Ocupación (%)";

    private final PeriodoAcademicoRepository periodoRepository;
    private final SeccionRepository seccionRepository;
    private final MatriculaRepository matriculaRepository;

    @Transactional(readOnly = true)
    public ReporteMatriculadosResponse matriculados(Long periodoId, Long cursoId, Long docenteId) {
        PeriodoAcademico periodo = periodoRepository.findById(periodoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Periodo no encontrado con id: " + periodoId));

        Map<Long, Long> matriculados = new HashMap<>();
        matriculaRepository.contarPorSeccion(periodoId, EstadoMatricula.ACTIVA)
                .forEach(fila -> matriculados.put((Long) fila[0], (Long) fila[1]));

        List<SeccionReporteResponse> secciones = seccionRepository.findByPeriodoIdOrderByIdAsc(periodoId).stream()
                .filter(s -> cursoId == null || s.getCurso().getId().equals(cursoId))
                .filter(s -> docenteId == null || s.getDocente().getId().equals(docenteId))
                .map(s -> toFila(s, matriculados.getOrDefault(s.getId(), 0L)))
                .toList();

        int totalVacantes = secciones.stream().mapToInt(SeccionReporteResponse::vacantes).sum();
        long totalMatriculados = secciones.stream().mapToLong(SeccionReporteResponse::matriculados).sum();
        return new ReporteMatriculadosResponse(periodo.getId(), periodo.getCodigo(), secciones,
                totalVacantes, totalMatriculados, ocupacion(totalMatriculados, totalVacantes));
    }

    public String aCsv(ReporteMatriculadosResponse reporte) {
        StringBuilder csv = new StringBuilder(CABECERA_CSV).append("\r\n");
        for (SeccionReporteResponse s : reporte.secciones()) {
            csv.append(String.join(",",
                    campo(reporte.periodoCodigo()), campo(s.seccionCodigo()), campo(s.cursoCodigo()),
                    campo(s.cursoNombre()), campo(s.docenteNombre()), campo(s.aula()),
                    String.valueOf(s.vacantes()), String.valueOf(s.matriculados()), s.ocupacion().toPlainString()))
                    .append("\r\n");
        }
        return csv.toString();
    }

    static BigDecimal ocupacion(long matriculados, int vacantes) {
        if (vacantes == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return BigDecimal.valueOf(matriculados * 100)
                .divide(BigDecimal.valueOf(vacantes), 1, RoundingMode.HALF_UP);
    }

    private static String campo(String valor) {
        if (valor == null) {
            return "";
        }
        if (valor.contains(",") || valor.contains("\"") || valor.contains("\n")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    private SeccionReporteResponse toFila(Seccion s, long matriculados) {
        Docente docente = s.getDocente();
        return new SeccionReporteResponse(
                s.getId(),
                s.getCodigo(),
                s.getCurso().getId(),
                s.getCurso().getCodigo(),
                s.getCurso().getNombre(),
                docente.getId(),
                docente.getNombres() + " " + docente.getApellidos(),
                s.getAula(),
                s.getVacantes(),
                matriculados,
                ocupacion(matriculados, s.getVacantes()));
    }
}
