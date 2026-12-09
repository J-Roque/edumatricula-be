package edu.upc.sistemas.edumatricula.iam.infraestructura;

import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByCorreo(String correo);

	boolean existsByCorreo(String correo);

}
