package edu.upc.sistemas.edumatricula.academico.aplicacion;

import edu.upc.sistemas.edumatricula.excepcion.*;
import edu.upc.sistemas.edumatricula.academico.dominio.Curso;
import edu.upc.sistemas.edumatricula.academico.infraestructura.CursoRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CursoDTO;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CursoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CursoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CursoService {

    private final CursoRepository cursoRepository;

    @Transactional(readOnly = true)
    public List<CursoResponse> listarTodos() {
        return cursoRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CursoResponse registrar(CursoRequest req) {
        if (cursoRepository.existsByCodigoIgnoreCase(req.codigo().trim())) {
            throw new RecursoDuplicadoException("Ya existe un curso con el código " + req.codigo());
        }
        if (req.creditos() == null || req.creditos() <= 0) {
            throw new ReglaNegocioException("Los créditos del curso deben ser mayores que 0");
        }

        Curso curso = Curso.builder()
                .codigo(req.codigo().trim().toUpperCase())
                .nombre(req.nombre().trim())
                .creditos(req.creditos())
                .activo(true)
                .build();

        return toResponse(cursoRepository.save(curso));
    }

    @Transactional
    public CursoResponse actualizar(Long id, CursoRequest req) {
        Curso curso = cursoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Curso no encontrado con id: " + id));

        if (cursoRepository.existsByCodigoIgnoreCaseAndIdNot(req.codigo().trim(), id)) {
            throw new RecursoDuplicadoException("El código " + req.codigo() + " ya está asignado a otro curso");
        }
        if (req.creditos() == null || req.creditos() <= 0) {
            throw new ReglaNegocioException("Los créditos del curso deben ser mayores que 0");
        }

        curso.setCodigo(req.codigo().trim().toUpperCase());
        curso.setNombre(req.nombre().trim());
        curso.setCreditos(req.creditos());

        return toResponse(cursoRepository.save(curso));
    }

    @Transactional
    public CursoResponse asignarPrerrequisito(Long cursoId, Long prerrequisitoId) {
        // Escenario EP05 / CA03.2 -> 422 Unprocessable Entity
        if (cursoId.equals(prerrequisitoId)) {
            throw new ReglaNegocioException("Un curso no puede ser prerrequisito de sí mismo");
        }

        Curso curso = cursoRepository.findById(cursoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Curso no encontrado con id: " + cursoId));

        Curso prerrequisito = cursoRepository.findById(prerrequisitoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Curso prerrequisito no encontrado con id: " + prerrequisitoId));

        if (curso.getPrerrequisitos().contains(prerrequisito)) {
            throw new RecursoDuplicadoException("El curso ya tiene asignado ese prerrequisito");
        }

        if (prerrequisito.getPrerrequisitos().contains(curso)) {
            throw new ReglaNegocioException("Dependencia circular: " + prerrequisito.getNombre() + " ya tiene a " + curso.getNombre() + " como prerrequisito");
        }

        curso.getPrerrequisitos().add(prerrequisito);
        return toResponse(cursoRepository.save(curso));
    }

    private CursoResponse toResponse(Curso c) {
        List<CursoDTO> prereqs = c.getPrerrequisitos().stream()
                .map(p -> new CursoDTO(p.getId(), p.getCodigo(), p.getNombre()))
                .toList();
        return new CursoResponse(c.getId(), c.getCodigo(), c.getNombre(), c.getCreditos(), c.getActivo(), prereqs);
    }
}