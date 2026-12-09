package edu.upc.sistemas.edumatricula.evaluacion.aplicacion;

import edu.upc.sistemas.edumatricula.academico.dominio.Seccion;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.EvaluacionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.EvaluacionRequest;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.EvaluacionResponse;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.RegistroEvaluacionesRequest;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EvaluacionService {

    private static final BigDecimal PESO_TOTAL = new BigDecimal("100");

    private final SeccionRepository seccionRepository;
    private final EvaluacionRepository evaluacionRepository;

    @Transactional
    public List<EvaluacionResponse> registrarEvaluaciones(
            Long seccionId,
            String correoDocente,
            RegistroEvaluacionesRequest request) {
        Seccion seccion = seccionRepository
                .findConBloqueoById(seccionId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la sección con id " + seccionId));

        validarPropietario(seccion, correoDocente);

        if (!evaluacionRepository
                .findBySeccion_Id(seccionId).isEmpty()) {
            throw new RecursoDuplicadoException(
                    "La sección ya tiene evaluaciones registradas");
        }

        validarPesos(request.evaluaciones());
        validarNombres(request.evaluaciones());

        List<Evaluacion> evaluaciones = request.evaluaciones()
                .stream()
                .map(datos -> Evaluacion.builder()
                        .seccion(seccion)
                        .nombre(datos.nombre().trim())
                        .peso(datos.peso())
                        .build())
                .toList();

        return evaluacionRepository.saveAll(evaluaciones)
                .stream()
                .map(EvaluacionService::aResponse)
                .toList();
    }

    Seccion obtenerSeccionPropia(
            Long seccionId,
            String correoDocente) {
        Seccion seccion = seccionRepository.findById(seccionId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la sección con id " + seccionId));

        validarPropietario(seccion, correoDocente);

        return seccion;
    }

    private void validarPropietario(
            Seccion seccion,
            String correoDocente) {
        Usuario usuario = seccion.getDocente().getUsuario();

        if (!usuario.estaActivo()
                || !usuario.getCorreo().equals(correoDocente)) {
            throw new AccessDeniedException(
                    "La sección no pertenece al docente autorizado");
        }
    }

    private void validarPesos(List<EvaluacionRequest> evaluaciones) {
        BigDecimal total = evaluaciones.stream()
                .map(EvaluacionRequest::peso)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(PESO_TOTAL) != 0) {
            throw new ReglaNegocioException(
                    "Los pesos de las evaluaciones deben sumar 100 %");
        }
    }

    private void validarNombres(List<EvaluacionRequest> evaluaciones) {
        Set<String> nombres = new HashSet<>();

        for (EvaluacionRequest evaluacion : evaluaciones) {
            String nombre = evaluacion.nombre()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            if (!nombres.add(nombre)) {
                throw new RecursoDuplicadoException(
                        "No se permiten nombres de evaluación duplicados");
            }
        }
    }

    static EvaluacionResponse aResponse(Evaluacion evaluacion) {
        return new EvaluacionResponse(
                evaluacion.getId(),
                evaluacion.getNombre(),
                evaluacion.getPeso());
    }
}