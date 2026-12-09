package edu.upc.sistemas.edumatricula.iam.aplicacion;

import edu.upc.sistemas.edumatricula.excepcion.CredencialesInvalidasException;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inicio de sesión (HU01): valida el correo y la contraseña y entrega un token JWT.
 */
@Service
public class AuthService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokenService;

	public AuthService(UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			TokenService tokenService) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
	}

	/**
	 * @throws CredencialesInvalidasException si el correo no existe, la contraseña no coincide
	 *         o el usuario está desactivado (el mensaje es el mismo en los tres casos)
	 */
	@Transactional(readOnly = true)
	public SesionIniciada iniciarSesion(String correo, String contrasena) {
		Usuario usuario = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correo))
				.filter(Usuario::estaActivo)
				.filter(encontrado -> passwordEncoder.matches(contrasena, encontrado.getContrasenaCifrada()))
				.orElseThrow(CredencialesInvalidasException::new);

		return new SesionIniciada(tokenService.generarToken(usuario), usuario.getRol());
	}

}
