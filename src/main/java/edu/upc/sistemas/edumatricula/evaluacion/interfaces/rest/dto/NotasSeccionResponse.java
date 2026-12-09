package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto;

import java.util.List;

public record NotasSeccionResponse(

        Long seccionId,
        List<EvaluacionResponse> evaluaciones,
        List<EstudianteMatriculado> estudiantes,
        List<NotaResponse> notas

) {

    public record EstudianteMatriculado(
            Long matriculaId,
            Long estudianteId,
            String codigo,
            String nombres,
            String apellidos) {
    }
}