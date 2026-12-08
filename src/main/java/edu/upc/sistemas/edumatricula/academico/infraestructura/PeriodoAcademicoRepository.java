package edu.upc.sistemas.edumatricula.academico.infraestructura;

import edu.upc.sistemas.edumatricula.academico.dominio.PeriodoAcademico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PeriodoAcademicoRepository extends JpaRepository<PeriodoAcademico, Long> {
    boolean existsByCodigoIgnoreCase(String codigo);
}
