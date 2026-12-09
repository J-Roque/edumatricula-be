package edu.upc.sistemas.edumatricula.excepcion;

/**
 * Los datos son válidos, pero la operación incumple una regla académica:
 * sección sin vacantes, cruce de horario, prerrequisito no aprobado, límite de créditos,
 * retiro fuera de plazo, etc. La API responde 422.
 * <pre>
 * if (!seccion.tieneVacantes()) {
 *     throw new ReglaNegocioException("La sección " + seccion.getCodigo() + " ya no tiene vacantes");
 * }
 * </pre>
 */
public class ReglaNegocioException extends RuntimeException {

	public ReglaNegocioException(String mensaje) {
		super(mensaje);
	}

}
