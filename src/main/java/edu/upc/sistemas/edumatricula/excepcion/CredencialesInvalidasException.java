package edu.upc.sistemas.edumatricula.excepcion;

/**
 * El correo no existe, la contraseña no coincide o el usuario está desactivado.
 * El mensaje es el mismo en los tres casos para no revelar qué dato falló.
 */
public class CredencialesInvalidasException extends RuntimeException {

	public static final String MENSAJE = "Correo o contraseña incorrectos";

	public CredencialesInvalidasException() {
		super(MENSAJE);
	}

}
