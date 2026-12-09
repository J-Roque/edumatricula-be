package edu.upc.sistemas.edumatricula.evaluacion.infraestructura;

import edu.upc.sistemas.edumatricula.evaluacion.dominio.Evaluacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvaluacionRepository
        extends JpaRepository<Evaluacion, Long> {

    List<Evaluacion> findBySeccion_Id(Long seccionId);
}