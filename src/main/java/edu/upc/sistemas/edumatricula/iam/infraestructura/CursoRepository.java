package edu.upc.sistemas.edumatricula.iam.infraestructura;

import edu.upc.sistemas.edumatricula.iam.dominio.Curso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CursoRepository extends JpaRepository<Curso, Long> {
    boolean existsByCodigoIgnoreCase(String codigo);
    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);
}
