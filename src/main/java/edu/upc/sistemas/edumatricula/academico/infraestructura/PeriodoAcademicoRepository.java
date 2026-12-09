package edu.upc.sistemas.edumatricula.academico.infraestructura;

import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;
import edu.upc.sistemas.edumatricula.academico.dominio.PeriodoAcademico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface PeriodoAcademicoRepository extends JpaRepository<PeriodoAcademico, Long> {
    boolean existsByCodigoIgnoreCase(String codigo);

    Optional<PeriodoAcademico> findFirstByEstadoAndInicioMatriculaLessThanEqualAndFinMatriculaGreaterThanEqualOrderByInicioMatriculaDesc(
            EstadoPeriodo estado, LocalDate inicio, LocalDate fin);
}
