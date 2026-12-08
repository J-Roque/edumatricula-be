package edu.upc.sistemas.edumatricula.academico.infraestructura;

import edu.upc.sistemas.edumatricula.academico.dominio.Docente;
import org.springframework.data.jpa.repository.JpaRepository;


public interface DocenteRepository extends JpaRepository<Docente, Long> {

}
