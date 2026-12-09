package edu.upc.sistemas.edumatricula.academico.infraestructura;

import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;
import edu.upc.sistemas.edumatricula.academico.dominio.Seccion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface SeccionRepository extends JpaRepository<Seccion, Long> {

    @EntityGraph(attributePaths = {"curso", "periodo", "docente"})
    List<Seccion> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"curso", "periodo", "docente"})
    List<Seccion> findByPeriodoIdOrderByIdAsc(Long periodoId);

    List<Seccion> findByDocenteIdAndPeriodoId(Long docenteId, Long periodoId);

    @EntityGraph(attributePaths = {"curso", "periodo", "docente"})
    List<Seccion> findByDocenteUsuarioCorreoIgnoreCaseOrderByIdAsc(String correo);

    boolean existsByPeriodoIdAndCodigoIgnoreCase(Long periodoId, String codigo);

    boolean existsByPeriodoIdAndCodigoIgnoreCaseAndIdNot(Long periodoId, String codigo, Long id);

    boolean existsByDocenteIdAndPeriodoEstado(Long docenteId, EstadoPeriodo estado);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    Optional<Seccion> findConBloqueoById(Long id);
}
