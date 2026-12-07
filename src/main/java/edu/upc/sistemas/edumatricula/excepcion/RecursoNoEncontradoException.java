package edu.upc.sistemas.edumatricula.excepcion;

/**
 * El recurso pedido no existe. La API responde 404.
 * <pre>
 * Estudiante estudiante = estudianteRepository.findById(id)
 *         .orElseThrow(() -&gt; new RecursoNoEncontradoException("No existe el estudiante con id " + id));
 * </pre>
 */
public class RecursoNoEncontradoException extends RuntimeException {

	public RecursoNoEncontradoException(String mensaje) {
		super(mensaje);
	}

}
