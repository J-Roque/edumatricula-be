package edu.upc.sistemas.edumatricula.evaluacion.aplicacion;

import edu.upc.sistemas.edumatricula.evaluacion.dominio.CondicionAcademica;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Nota;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PromedioService {

    private static final BigDecimal PESO_TOTAL = new BigDecimal("100");

    private static final int NOTA_MINIMA_APROBATORIA = 13;

    public ResultadoPromedio calcular(
            List<Evaluacion> evaluaciones,
            List<Nota> notas) {

        if (evaluaciones.isEmpty()) {
            return enCurso();
        }

        validarPesos(evaluaciones);

        Map<Long, BigDecimal> notasPorEvaluacion = new HashMap<>();

        for (Nota nota : notas) {
            notasPorEvaluacion.put(
                    nota.getEvaluacion().getId(),
                    nota.getValor());
        }

        BigDecimal sumaPonderada = BigDecimal.ZERO;

        for (Evaluacion evaluacion : evaluaciones) {

            BigDecimal valor = notasPorEvaluacion.get(
                    evaluacion.getId());

            if (valor == null) {
                return enCurso();
            }

            BigDecimal aporte = valor
                    .multiply(evaluacion.getPeso())
                    .movePointLeft(2);

            sumaPonderada = sumaPonderada.add(aporte);
        }

        int promedio = sumaPonderada
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact();

        CondicionAcademica condicion = promedio >= NOTA_MINIMA_APROBATORIA
                ? CondicionAcademica.APROBADO
                : CondicionAcademica.DESAPROBADO;

        return new ResultadoPromedio(
                sumaPonderada,
                promedio,
                condicion);
    }

    private void validarPesos(
            List<Evaluacion> evaluaciones) {

        BigDecimal sumaPesos = evaluaciones.stream()
                .map(Evaluacion::getPeso)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add);

        if (sumaPesos.compareTo(PESO_TOTAL) != 0) {
            throw new ReglaNegocioException(
                    "Los pesos de las evaluaciones deben sumar 100%");
        }
    }

    private ResultadoPromedio enCurso() {
        return new ResultadoPromedio(
                null,
                null,
                CondicionAcademica.EN_CURSO);
    }
}