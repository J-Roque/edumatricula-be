package edu.upc.sistemas.edumatricula.iam.infraestructura;

import edu.upc.sistemas.edumatricula.iam.dominio.Docente;
import org.springframework.data.jpa.repository.JpaRepository;


public interface DocenteRepository extends JpaRepository<Docente, Long> {

}
