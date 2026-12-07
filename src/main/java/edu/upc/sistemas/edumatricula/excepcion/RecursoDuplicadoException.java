package edu.upc.sistemas.edumatricula.excepcion;

/**
 * Ya existe un registro con el mismo dato único (DNI, correo, código de curso, etc.). La API responde 409.
 * <pre>
 * if (estudianteRepository.existsByDni(dni)) {
 *     throw new RecursoDuplicadoException("Ya existe un estudiante con el DNI " + dni);
 * }
 * </pre>
 */
public class RecursoDuplicadoException extends RuntimeException {

	public RecursoDuplicadoException(String mensaje) {
		super(mensaje);
	}

}
