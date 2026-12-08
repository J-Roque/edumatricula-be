package edu.upc.sistemas.edumatricula.iam.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.Locale;

/**
 * Cuenta con la que una persona inicia sesión.
 * La contraseña se guarda siempre cifrada con BCrypt, nunca en texto plano.
 */
@Entity
@Table(name = "usuario")
@Setter
@Getter
@Builder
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
	private boolean activo = true;

	protected Usuario() {
	}

	public Usuario(String correo, String contrasenaCifrada, Rol rol) {
		this.correo = normalizarCorreo(correo);
		this.contrasenaCifrada = contrasenaCifrada;
		this.rol = rol;
	}

	/**
	 * Deja el correo en minúsculas y sin espacios, para que "Ana@X.pe " y "ana@x.pe" sean el mismo usuario.
	 */
	public static String normalizarCorreo(String correo) {
		return correo == null ? null : correo.trim().toLowerCase(Locale.ROOT);
	}

	public void desactivar() {
		this.activo = false;
	}

	public boolean estaActivo() {
		return activo;
	}

	public Long getId() {
		return id;
	}

	public String getCorreo() {
		return correo;
	}

	public String getContrasenaCifrada() {
		return contrasenaCifrada;
	}

	public Rol getRol() {
		return rol;
	}


}
