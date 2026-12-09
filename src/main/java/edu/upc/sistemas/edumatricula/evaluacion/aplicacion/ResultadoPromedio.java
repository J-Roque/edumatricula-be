package edu.upc.sistemas.edumatricula.evaluacion.aplicacion;

import edu.upc.sistemas.edumatricula.evaluacion.dominio.CondicionAcademica;

import java.math.BigDecimal;

public record ResultadoPromedio(
        BigDecimal promedioPonderado,
        Integer promedio,
        CondicionAcademica condicion) {
}