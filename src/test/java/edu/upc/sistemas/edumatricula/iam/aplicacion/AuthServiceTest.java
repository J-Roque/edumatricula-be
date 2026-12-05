package edu.upc.sistemas.edumatricula.iam.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.upc.sistemas.edumatricula.excepcion.CredencialesInvalidasException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	private static final String CORREO = "ana@edumatricula.local";
	private static final String CONTRASENA = "Clave123!";
	private static final String CONTRASENA_CIFRADA = "$2a$10$cifrada";

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private TokenService tokenService;

	@InjectMocks
	private AuthService authService;

	@Test
	void debeIniciarSesionConCredencialesCorrectas() {
		Usuario usuario = new Usuario(CORREO, CONTRASENA_CIFRADA, Rol.ESTUDIANTE);
		when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(CONTRASENA, CONTRASENA_CIFRADA)).thenReturn(true);
		when(tokenService.generarToken(usuario)).thenReturn("token-generado");

		SesionIniciada sesion = authService.iniciarSesion(CORREO, CONTRASENA);

		assertThat(sesion.token()).isEqualTo("token-generado");
		assertThat(sesion.rol()).isEqualTo(Rol.ESTUDIANTE);
	}

	@Test
	void debeBuscarElCorreoSinEspaciosNiMayusculas() {
		Usuario usuario = new Usuario(CORREO, CONTRASENA_CIFRADA, Rol.ESTUDIANTE);
		when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches(CONTRASENA, CONTRASENA_CIFRADA)).thenReturn(true);

		authService.iniciarSesion("  Ana@EduMatricula.local ", CONTRASENA);

		verify(usuarioRepository).findByCorreo(CORREO);
	}

	@Test
	void debeRechazarContrasenaIncorrecta() {
		Usuario usuario = new Usuario(CORREO, CONTRASENA_CIFRADA, Rol.ESTUDIANTE);
		when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches("otraClave", CONTRASENA_CIFRADA)).thenReturn(false);

		assertThatThrownBy(() -> authService.iniciarSesion(CORREO, "otraClave"))
				.isInstanceOf(CredencialesInvalidasException.class)
				.hasMessage(CredencialesInvalidasException.MENSAJE);
		verify(tokenService, never()).generarToken(any());
	}

	@Test
	void debeRechazarCorreoNoRegistradoConElMismoMensaje() {
		when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> authService.iniciarSesion(CORREO, CONTRASENA))
				.isInstanceOf(CredencialesInvalidasException.class)
				.hasMessage(CredencialesInvalidasException.MENSAJE);
		verify(tokenService, never()).generarToken(any());
	}

	@Test
	void debeRechazarUsuarioDesactivado() {
		Usuario usuario = new Usuario(CORREO, CONTRASENA_CIFRADA, Rol.ESTUDIANTE);
		usuario.desactivar();
		when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.of(usuario));

		assertThatThrownBy(() -> authService.iniciarSesion(CORREO, CONTRASENA))
				.isInstanceOf(CredencialesInvalidasException.class)
				.hasMessage(CredencialesInvalidasException.MENSAJE);
		verify(tokenService, never()).generarToken(any());
	}

}
