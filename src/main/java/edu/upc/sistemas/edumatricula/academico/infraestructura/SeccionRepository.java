package edu.upc.sistemas.edumatricula.academico.infraestructura;

import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;
import edu.upc.sistemas.edumatricula.academico.dominio.Seccion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeccionRepository extends JpaRepository<Seccion, Long> {

    @EntityGraph(attributePaths = {"curso", "periodo", "docente"})
    List<Seccion> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"curso", "periodo", "docente"})
    List<Seccion> findByPeriodoIdOrderByIdAsc(Long periodoId);

    List<Seccion> findByDocenteIdAndPeriodoId(Long docenteId, Long periodoId);

    boolean existsByPeriodoIdAndCodigoIgnoreCase(Long periodoId, String codigo);

    boolean existsByPeriodoIdAndCodigoIgnoreCaseAndIdNot(Long periodoId, String codigo, Long id);

    boolean existsByDocenteIdAndPeriodoEstado(Long docenteId, EstadoPeriodo estado);
}
