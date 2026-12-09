package edu.upc.sistemas.edumatricula.evaluacion.aplicacion;

import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Nota;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.EvaluacionRepository;
import edu.upc.sistemas.edumatricula.evaluacion.infraestructura.NotaRepository;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.*;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotaService {

    private final NotaRepository notaRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final MatriculaRepository matriculaRepository;
    private final EvaluacionService evaluacionService;

    @Transactional(readOnly = true)
    public NotasSeccionResponse consultarNotas(
            Long seccionId,
            String correoDocente) {
        evaluacionService.obtenerSeccionPropia(
                seccionId, correoDocente);

        List<EvaluacionResponse> evaluaciones = evaluacionRepository.findBySeccion_Id(seccionId)
                .stream()
                .sorted(Comparator.comparing(Evaluacion::getId))
                .map(EvaluacionService::aResponse)
                .toList();

        List<Matricula> matriculas = obtenerMatriculasActivas(seccionId);

        List<NotasSeccionResponse.EstudianteMatriculado> estudiantes = matriculas.stream()
                .map(this::aEstudianteMatriculado)
                .toList();

        Set<Long> matriculasActivas = matriculas.stream()
                .map(Matricula::getId)
                .collect(Collectors.toSet());

        List<NotaResponse> notas = notaRepository.findByEvaluacion_Seccion_Id(seccionId)
                .stream()
                .filter(nota -> matriculasActivas.contains(
                        nota.getMatricula().getId()))
                .map(this::aResponse)
                .toList();

        return new NotasSeccionResponse(
                seccionId,
                evaluaciones,
                estudiantes,
                notas);
    }

    @Transactional
    public List<NotaResponse> registrarNotas(
            Long seccionId,
            String correoDocente,
            RegistroNotasRequest request) {
        evaluacionService.obtenerSeccionPropia(
                seccionId, correoDocente);

        Map<Long, Matricula> matriculas = obtenerMatriculasActivas(seccionId)
                .stream()
                .collect(Collectors.toMap(
                        Matricula::getId,
                        Function.identity()));

        Map<Long, Evaluacion> evaluaciones = evaluacionRepository.findBySeccion_Id(seccionId)
                .stream()
                .collect(Collectors.toMap(
                        Evaluacion::getId,
                        Function.identity()));

        Map<ClaveNota, Nota> notasExistentes = notaRepository.findByEvaluacion_Seccion_Id(seccionId)
                .stream()
                .collect(Collectors.toMap(
                        nota -> new ClaveNota(
                                nota.getMatricula().getId(),
                                nota.getEvaluacion().getId()),
                        Function.identity()));

        Set<ClaveNota> notasProcesadas = new HashSet<>();
        List<Nota> cambios = new ArrayList<>();

        for (NotaRequest datos : request.notas()) {

            Matricula matricula = matriculas.get(datos.matriculaId());

            if (matricula == null) {
                throw new ReglaNegocioException(
                        "La matrícula no está activa o no pertenece a la sección");
            }

            Evaluacion evaluacion = evaluaciones.get(datos.evaluacionId());

            if (evaluacion == null) {
                throw new ReglaNegocioException(
                        "La evaluación no pertenece a la sección");
            }

            ClaveNota clave = new ClaveNota(
                    datos.matriculaId(),
                    datos.evaluacionId());

            if (!notasProcesadas.add(clave)) {
                throw new ReglaNegocioException(
                        "La solicitud contiene notas duplicadas");
            }

            Nota nota = notasExistentes.get(clave);

            if (nota == null) {
                nota = Nota.builder()
                        .matricula(matricula)
                        .evaluacion(evaluacion)
                        .build();
            }

            nota.setValor(datos.valor());

            cambios.add(nota);
        }

        return notaRepository.saveAll(cambios)
                .stream()
                .map(this::aResponse)
                .toList();
    }

    private List<Matricula> obtenerMatriculasActivas(Long seccionId) {
        return matriculaRepository
                .findBySeccionIdAndEstadoOrderByIdAsc(
                        seccionId,
                        EstadoMatricula.ACTIVA);
    }

    private NotasSeccionResponse.EstudianteMatriculado aEstudianteMatriculado(Matricula matricula) {

        var estudiante = matricula.getEstudiante();

        return new NotasSeccionResponse.EstudianteMatriculado(
                matricula.getId(),
                estudiante.getId(),
                estudiante.getCodigo(),
                estudiante.getNombres(),
                estudiante.getApellidos());
    }

    private NotaResponse aResponse(Nota nota) {
        return new NotaResponse(
                nota.getId(),
                nota.getMatricula().getId(),
                nota.getEvaluacion().getId(),
                nota.getValor());
    }

    private record ClaveNota(
            Long matriculaId,
            Long evaluacionId) {
    }
}