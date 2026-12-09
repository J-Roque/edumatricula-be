package edu.upc.sistemas.edumatricula.evaluacion.infraestructura;

import edu.upc.sistemas.edumatricula.evaluacion.dominio.Nota;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotaRepository
        extends JpaRepository<Nota, Long> {

    List<Nota> findByEvaluacion_Seccion_Id(Long seccionId);

    List<Nota> findByMatricula_Id(Long matriculaId);

    Optional<Nota> findByMatricula_IdAndEvaluacion_Id(
            Long matriculaId,
            Long evaluacionId);
}