package edu.upc.sistemas.edumatricula.matricula.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import edu.upc.sistemas.edumatricula.academico.dominio.Curso;
import edu.upc.sistemas.edumatricula.academico.dominio.Docente;
import edu.upc.sistemas.edumatricula.academico.dominio.PeriodoAcademico;
import edu.upc.sistemas.edumatricula.academico.dominio.Seccion;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.ReporteMatriculadosResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

	@Mock
	private PeriodoAcademicoRepository periodoRepository;

	@Mock
	private SeccionRepository seccionRepository;

	@Mock
	private MatriculaRepository matriculaRepository;

	private ReporteService reporteService;
	private PeriodoAcademico periodo;
	private Docente torres;
	private Docente rojas;
	private Curso cocina;
	private Curso contabilidad;

	@BeforeEach
	void prepararDatos() {
		reporteService = new ReporteService(periodoRepository, seccionRepository, matriculaRepository);
		periodo = PeriodoAcademico.builder().id(1L).codigo("2027-I").build();
		torres = Docente.builder().id(3L).nombres("Miguel").apellidos("Torres").build();
		rojas = Docente.builder().id(4L).nombres("Carmen").apellidos("Rojas").build();
		cocina = Curso.builder().id(10L).codigo("GA101").nombre("Cocina básica").build();
		contabilidad = Curso.builder().id(11L).codigo("CO101").nombre("Contabilidad general").build();

		lenient().when(periodoRepository.findById(1L)).thenReturn(Optional.of(periodo));
		lenient().when(seccionRepository.findByPeriodoIdOrderByIdAsc(1L)).thenReturn(List.of(
				seccion(100L, "GA101-A", cocina, rojas, 30),
				seccion(101L, "GA101-B", cocina, torres, 20),
				seccion(102L, "CO101-A", contabilidad, torres, 40)));
		lenient().when(matriculaRepository.contarPorSeccion(1L, EstadoMatricula.ACTIVA))
				.thenReturn(List.of(new Object[] { 100L, 3L }, new Object[] { 102L, 30L }));
	}

	private Seccion seccion(Long id, String codigo, Curso curso, Docente docente, int vacantes) {
		return Seccion.builder().id(id).codigo(codigo).curso(curso).docente(docente).periodo(periodo)
				.aula("Aula 1").vacantes(vacantes).build();
	}

	@Test
	void muestraVacantesMatriculadosYOcupacionDeCadaSeccion() {
		ReporteMatriculadosResponse reporte = reporteService.matriculados(1L, null, null);

		assertEquals(3, reporte.secciones().size());
		assertEquals(3L, reporte.secciones().get(0).matriculados());
		assertEquals(new BigDecimal("10.0"), reporte.secciones().get(0).ocupacion());
		assertEquals(0L, reporte.secciones().get(1).matriculados());
		assertEquals(new BigDecimal("75.0"), reporte.secciones().get(2).ocupacion());
		assertEquals(90, reporte.totalVacantes());
		assertEquals(33L, reporte.totalMatriculados());
		assertEquals(new BigDecimal("36.7"), reporte.ocupacion());
	}

	@Test
	void filtraPorCursoYPorDocente() {
		ReporteMatriculadosResponse porCurso = reporteService.matriculados(1L, 10L, null);
		assertEquals(List.of("GA101-A", "GA101-B"),
				porCurso.secciones().stream().map(s -> s.seccionCodigo()).toList());

		ReporteMatriculadosResponse porDocente = reporteService.matriculados(1L, null, 3L);
		assertEquals(List.of("GA101-B", "CO101-A"),
				porDocente.secciones().stream().map(s -> s.seccionCodigo()).toList());
		assertEquals(60, porDocente.totalVacantes());

		ReporteMatriculadosResponse ambos = reporteService.matriculados(1L, 11L, 4L);
		assertTrue(ambos.secciones().isEmpty());
		assertEquals(new BigDecimal("0.0"), ambos.ocupacion());
	}

	@Test
	void exportaElReporteACsv() {
		String csv = reporteService.aCsv(reporteService.matriculados(1L, null, null));
		String[] lineas = csv.split("\r\n");

		assertEquals(4, lineas.length);
		assertEquals("Periodo,Sección,Código del curso,Curso,Docente,Aula,Vacantes,Matriculados,Ocupación (%)", lineas[0]);
		assertEquals("2027-I,GA101-A,GA101,Cocina básica,Carmen Rojas,Aula 1,30,3,10.0", lineas[1]);
		assertEquals("2027-I,CO101-A,CO101,Contabilidad general,Miguel Torres,Aula 1,40,30,75.0", lineas[3]);
	}

	@Test
	void rechazaUnPeriodoQueNoExiste() {
		when(periodoRepository.findById(9L)).thenReturn(Optional.empty());

		assertThrows(RecursoNoEncontradoException.class, () -> reporteService.matriculados(9L, null, null));
	}

	@ParameterizedTest
	@CsvSource({ "0, 30, 0.0", "15, 30, 50.0", "30, 30, 100.0", "1, 3, 33.3", "2, 3, 66.7", "5, 0, 0.0" })
	void calculaLaOcupacionConUnDecimal(long matriculados, int vacantes, String esperado) {
		assertEquals(new BigDecimal(esperado), ReporteService.ocupacion(matriculados, vacantes));
	}
}
