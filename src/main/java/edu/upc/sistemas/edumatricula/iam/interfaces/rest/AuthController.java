package edu.upc.sistemas.edumatricula.iam.interfaces.rest;

import edu.upc.sistemas.edumatricula.iam.aplicacion.AuthService;
import edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto.LoginRequest;
import edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión de estudiantes, docentes y secretaría")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	@SecurityRequirements
	@Operation(summary = "Iniciar sesión",
			description = "Valida el correo y la contraseña y devuelve un token JWT con el rol del usuario.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Sesión iniciada"),
			@ApiResponse(responseCode = "400", description = "Falta el correo o la contraseña"),
			@ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos")
	})
	public LoginResponse iniciarSesion(@Valid @RequestBody LoginRequest solicitud) {
		return LoginResponse.desde(authService.iniciarSesion(solicitud.correo(), solicitud.contrasena()));
	}

}
