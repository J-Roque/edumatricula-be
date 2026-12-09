package edu.upc.sistemas.edumatricula.matricula.infraestructura;

import edu.upc.sistemas.edumatricula.matricula.aplicacion.CursosAprobados;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CursosAprobadosProvisional implements CursosAprobados {

    @Override
    public Set<Long> deEstudiante(Long estudianteId) {
        return Set.of();
    }
}
