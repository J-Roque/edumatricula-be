package edu.upc.sistemas.edumatricula.academico.aplicacion;

import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.academico.dominio.PeriodoAcademico;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.PeriodoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.PeriodoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PeriodoService {

    private final PeriodoAcademicoRepository periodoRepository;

    @Transactional(readOnly = true)
    public List<PeriodoResponse> listarTodos() {
        return periodoRepository.findAll(Sort.by(Sort.Direction.DESC, "inicioMatricula")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PeriodoResponse registrar(PeriodoRequest req) {
        String codigo = req.codigo().trim().toUpperCase();
        if (periodoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new RecursoDuplicadoException("Ya existe un periodo con el código " + codigo);
        }
        if (!req.finMatricula().isAfter(req.inicioMatricula())) {
            throw new ReglaNegocioException("El fin de la matrícula debe ser posterior a su inicio");
        }
        if (req.finRetiro().isBefore(req.inicioMatricula())) {
            throw new ReglaNegocioException("El fin del retiro no puede ser anterior al inicio de la matrícula");
        }

        PeriodoAcademico periodo = PeriodoAcademico.builder()
                .codigo(codigo)
                .inicioMatricula(req.inicioMatricula())
                .finMatricula(req.finMatricula())
                .finRetiro(req.finRetiro())
                .maxCreditos(req.maxCreditos())
                .build();

        return toResponse(periodoRepository.save(periodo));
    }

    private PeriodoResponse toResponse(PeriodoAcademico p) {
        return new PeriodoResponse(p.getId(), p.getCodigo(), p.getInicioMatricula(), p.getFinMatricula(),
                p.getFinRetiro(), p.getMaxCreditos(), p.getEstado());
    }
}
