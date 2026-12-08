package edu.upc.sistemas.edumatricula.matricula.aplicacion;

import java.util.Set;

public interface CursosAprobados {
    Set<Long> deEstudiante(Long estudianteId);
}
