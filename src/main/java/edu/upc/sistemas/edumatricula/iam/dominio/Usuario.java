package edu.upc.sistemas.edumatricula.iam.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Locale;

/**
 * Cuenta con la que una persona inicia sesión.
 * La contraseña se guarda siempre cifrada con BCrypt, nunca en texto plano.
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 120)
	private String correo;

	@Column(name = "contrasena", nullable = false, length = 100)
	private String contrasenaCifrada;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Rol rol;

	@Column(nullable = false)
	@Builder.Default
	private boolean activo = true;

	public Usuario(String correo, String contrasenaCifrada, Rol rol) {
		this.correo = normalizarCorreo(correo);
		this.contrasenaCifrada = contrasenaCifrada;
		this.rol = rol;
		this.activo = true;
	}

	/**
	 * Deja el correo en minúsculas y sin espacios, para que "Ana@X.pe " y "ana@x.pe" sean el mismo usuario.
	 */
	public static String normalizarCorreo(String correo) {
		return correo == null ? null : correo.trim().toLowerCase(Locale.ROOT);
	}

	public void setCorreo(String correo) {
		this.correo = normalizarCorreo(correo);
	}

	public void desactivar() {
		this.activo = false;
	}

	public boolean estaActivo() {
		return activo;
	}

}
