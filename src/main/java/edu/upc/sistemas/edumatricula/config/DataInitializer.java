package edu.upc.sistemas.edumatricula.config;

import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea la cuenta de secretaría al arrancar si todavía no existe.
 * Sin ella nadie podría iniciar sesión, porque la secretaría es quien registra a estudiantes y docentes.
 * El correo y la contraseña se configuran con SECRETARIA_CORREO y SECRETARIA_CONTRASENA.
 */
@Component
public class DataInitializer implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final String correoSecretaria;
	private final String contrasenaSecretaria;

	public DataInitializer(UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			@Value("${edumatricula.inicial.secretaria-correo}") String correoSecretaria,
			@Value("${edumatricula.inicial.secretaria-contrasena}") String contrasenaSecretaria) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.correoSecretaria = Usuario.normalizarCorreo(correoSecretaria);
		this.contrasenaSecretaria = contrasenaSecretaria;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments argumentos) {
		if (usuarioRepository.existsByCorreo(correoSecretaria)) {
			return;
		}
		usuarioRepository.save(new Usuario(
				correoSecretaria, passwordEncoder.encode(contrasenaSecretaria), Rol.SECRETARIA));
		log.info("Se creó la cuenta inicial de secretaría: {}", correoSecretaria);
	}

}
