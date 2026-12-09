package edu.upc.sistemas.edumatricula.academico.infraestructura;

import edu.upc.sistemas.edumatricula.academico.dominio.Estudiante;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {
    boolean existsByDni(String dni);
    boolean existsByDniAndIdNot(String dni, Long id);
    Optional<Estudiante> findByUsuarioCorreoIgnoreCase(String correo);
}
