package edu.upc.sistemas.edumatricula.academico.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;
import edu.upc.sistemas.edumatricula.academico.dominio.PeriodoAcademico;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.PeriodoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.PeriodoResponse;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PeriodoServiceTest {

	private static final LocalDate INICIO = LocalDate.of(2027, 3, 1);

	@Mock
	private PeriodoAcademicoRepository periodoRepository;

	@InjectMocks
	private PeriodoService periodoService;

	private PeriodoService conFecha(LocalDate hoy) {
		Clock reloj = Clock.fixed(hoy.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
		return new PeriodoService(periodoRepository, reloj);
	}

	@Test
	void debeDevolverElPeriodoConMatriculaAbiertaHoy() {
		LocalDate hoy = INICIO.plusDays(3);
		PeriodoAcademico periodo = PeriodoAcademico.builder().id(4L).codigo("2027-I").inicioMatricula(INICIO)
				.finMatricula(INICIO.plusDays(14)).finRetiro(INICIO.plusDays(30)).maxCreditos(22).build();
		when(periodoRepository
				.findFirstByEstadoAndInicioMatriculaLessThanEqualAndFinMatriculaGreaterThanEqualOrderByInicioMatriculaDesc(
						EstadoPeriodo.ABIERTO, hoy, hoy))
				.thenReturn(Optional.of(periodo));

		PeriodoResponse vigente = conFecha(hoy).vigente();

		assertThat(vigente.id()).isEqualTo(4L);
		assertThat(vigente.codigo()).isEqualTo("2027-I");
	}

	@Test
	void debeResponderNoEncontradoSiNoHayMatriculaAbierta() {
		LocalDate hoy = INICIO.minusDays(10);
		when(periodoRepository
				.findFirstByEstadoAndInicioMatriculaLessThanEqualAndFinMatriculaGreaterThanEqualOrderByInicioMatriculaDesc(
						EstadoPeriodo.ABIERTO, hoy, hoy))
				.thenReturn(Optional.empty());

		assertThatThrownBy(() -> conFecha(hoy).vigente())
				.isInstanceOf(RecursoNoEncontradoException.class)
				.hasMessageContaining("No hay un periodo con matrícula abierta");
	}

	private static PeriodoRequest solicitud(LocalDate finMatricula, LocalDate finRetiro) {
		return new PeriodoRequest(" 2027-i ", INICIO, finMatricula, finRetiro, 22);
	}

	@Test
	void debeRegistrarElPeriodoAbiertoCuandoLasFechasSonValidas() {
		when(periodoRepository.existsByCodigoIgnoreCase("2027-I")).thenReturn(false);
		when(periodoRepository.save(any(PeriodoAcademico.class))).thenAnswer(inv -> inv.getArgument(0));

		PeriodoResponse periodo = periodoService.registrar(solicitud(INICIO.plusDays(14), INICIO.plusDays(30)));

		assertThat(periodo.codigo()).isEqualTo("2027-I");
		assertThat(periodo.estado()).isEqualTo(EstadoPeriodo.ABIERTO);
		assertThat(periodo.maxCreditos()).isEqualTo(22);
	}

	@Test
	void debeRechazarElPeriodoSiLaMatriculaTerminaAntesDeEmpezar() {
		when(periodoRepository.existsByCodigoIgnoreCase("2027-I")).thenReturn(false);

		assertThatThrownBy(() -> periodoService.registrar(solicitud(INICIO.minusDays(1), INICIO.plusDays(30))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("posterior a su inicio");
		verify(periodoRepository, never()).save(any());
	}

	@Test
	void debeRechazarElPeriodoSiLaMatriculaTerminaElMismoDiaQueEmpieza() {
		when(periodoRepository.existsByCodigoIgnoreCase("2027-I")).thenReturn(false);

		assertThatThrownBy(() -> periodoService.registrar(solicitud(INICIO, INICIO.plusDays(30))))
				.isInstanceOf(ReglaNegocioException.class);
	}

	@Test
	void debeRechazarElPeriodoSiElRetiroTerminaAntesDeLaMatricula() {
		when(periodoRepository.existsByCodigoIgnoreCase("2027-I")).thenReturn(false);

		assertThatThrownBy(() -> periodoService.registrar(solicitud(INICIO.plusDays(14), INICIO.minusDays(1))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("retiro");
	}

	@Test
	void debeRechazarUnCodigoDePeriodoRepetido() {
		when(periodoRepository.existsByCodigoIgnoreCase("2027-I")).thenReturn(true);

		assertThatThrownBy(() -> periodoService.registrar(solicitud(INICIO.plusDays(14), INICIO.plusDays(30))))
				.isInstanceOf(RecursoDuplicadoException.class);
	}
}
