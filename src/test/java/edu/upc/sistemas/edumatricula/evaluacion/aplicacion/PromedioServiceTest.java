package edu.upc.sistemas.edumatricula.evaluacion.aplicacion;

import edu.upc.sistemas.edumatricula.evaluacion.dominio.CondicionAcademica;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import edu.upc.sistemas.edumatricula.evaluacion.dominio.Nota;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PromedioServiceTest {

    private final PromedioService promedioService = new PromedioService();

    @Test
    void debeCalcularPromedioPonderadoCorrectamente() {

        Evaluacion pc = evaluacion(1L, "30");
        Evaluacion parcial = evaluacion(2L, "30");
        Evaluacion finalExamen = evaluacion(3L, "40");

        ResultadoPromedio resultado = promedioService.calcular(
                List.of(pc, parcial, finalExamen),
                List.of(
                        nota(pc, "12"),
                        nota(parcial, "14"),
                        nota(finalExamen, "16")));

        assertEquals(
                0,
                new BigDecimal("14.2")
                        .compareTo(resultado.promedioPonderado()));

        assertEquals(14, resultado.promedio());
        assertEquals(
                CondicionAcademica.APROBADO,
                resultado.condicion());
    }

    @ParameterizedTest
    @CsvSource({
            "12.5, 13, APROBADO",
            "12.4, 12, DESAPROBADO"
    })
    void debeRedondearPromedioYDeterminarCondicion(
            String valor,
            int promedioEsperado,
            CondicionAcademica condicionEsperada) {

        Evaluacion examen = evaluacion(1L, "100");

        ResultadoPromedio resultado = promedioService.calcular(
                List.of(examen),
                List.of(nota(examen, valor)));

        assertEquals(promedioEsperado, resultado.promedio());
        assertEquals(condicionEsperada, resultado.condicion());
    }

    @Test
    void debeRetornarEnCursoCuandoFaltaUnaNota() {

        Evaluacion pc = evaluacion(1L, "30");
        Evaluacion parcial = evaluacion(2L, "30");
        Evaluacion finalExamen = evaluacion(3L, "40");

        ResultadoPromedio resultado = promedioService.calcular(
                List.of(pc, parcial, finalExamen),
                List.of(
                        nota(pc, "12"),
                        nota(parcial, "14")));

        assertNull(resultado.promedioPonderado());
        assertNull(resultado.promedio());
        assertEquals(
                CondicionAcademica.EN_CURSO,
                resultado.condicion());
    }

    @Test
    void debeRetornarEnCursoCuandoNoHayNotas() {

        Evaluacion examen = evaluacion(1L, "100");

        ResultadoPromedio resultado = promedioService.calcular(
                List.of(examen),
                List.of());

        assertNull(resultado.promedioPonderado());
        assertNull(resultado.promedio());
        assertEquals(
                CondicionAcademica.EN_CURSO,
                resultado.condicion());
    }

    @Test
    void debeRetornarEnCursoCuandoNoHayEvaluaciones() {

        ResultadoPromedio resultado = promedioService.calcular(
                List.of(),
                List.of());

        assertNull(resultado.promedioPonderado());
        assertNull(resultado.promedio());
        assertEquals(
                CondicionAcademica.EN_CURSO,
                resultado.condicion());
    }

    @ParameterizedTest
    @ValueSource(strings = { "40", "60" })
    void debeRechazarPesosQueNoSumanCien(
            String segundoPeso) {

        Evaluacion pc = evaluacion(1L, "50");
        Evaluacion examen = evaluacion(2L, segundoPeso);

        ReglaNegocioException excepcion = assertThrows(
                ReglaNegocioException.class,
                () -> promedioService.calcular(
                        List.of(pc, examen),
                        List.of(
                                nota(pc, "15"),
                                nota(examen, "16"))));

        assertEquals(
                "Los pesos de las evaluaciones deben sumar 100%",
                excepcion.getMessage());
    }

    @Test
    void debeConsiderarCeroComoNotaRegistrada() {

        Evaluacion examen = evaluacion(1L, "100");

        ResultadoPromedio resultado = promedioService.calcular(
                List.of(examen),
                List.of(nota(examen, "0")));

        assertEquals(0, resultado.promedio());
        assertEquals(
                CondicionAcademica.DESAPROBADO,
                resultado.condicion());
    }

    @Test
    void debeCalcularPromedioMaximoDeVeinte() {

        Evaluacion examen = evaluacion(1L, "100");

        ResultadoPromedio resultado = promedioService.calcular(
                List.of(examen),
                List.of(nota(examen, "20")));

        assertEquals(20, resultado.promedio());
        assertEquals(
                CondicionAcademica.APROBADO,
                resultado.condicion());
    }

    private Evaluacion evaluacion(Long id, String peso) {

        return Evaluacion.builder()
                .id(id)
                .nombre("Evaluacion " + id)
                .peso(new BigDecimal(peso))
                .build();
    }

    private Nota nota(Evaluacion evaluacion, String valor) {

        return Nota.builder()
                .evaluacion(evaluacion)
                .valor(new BigDecimal(valor))
                .build();
    }
}