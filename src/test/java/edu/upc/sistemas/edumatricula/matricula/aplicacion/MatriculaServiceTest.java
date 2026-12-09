package edu.upc.sistemas.edumatricula.matricula.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.upc.sistemas.edumatricula.academico.dominio.*;
import edu.upc.sistemas.edumatricula.academico.infraestructura.EstudianteRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import edu.upc.sistemas.edumatricula.matricula.infraestructura.MatriculaRepository;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.MatriculaResponse;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.OfertaSeccionResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MatriculaServiceTest {

	private static final String CORREO = "ana@edumatricula.local";
	private static final LocalDate HOY = LocalDate.of(2027, 3, 5);

	@Mock
	private MatriculaRepository matriculaRepository;

	@Mock
	private SeccionRepository seccionRepository;

	@Mock
	private PeriodoAcademicoRepository periodoRepository;

	@Mock
	private EstudianteRepository estudianteRepository;

	@Mock
	private CursosAprobados cursosAprobados;

	private MatriculaService matriculaService;
	private PeriodoAcademico periodo;
	private Estudiante estudiante;
	private Docente docente;
	private final List<Seccion> yaMatriculadas = new ArrayList<>();

	@BeforeEach
	void prepararDatos() {
		Clock reloj = Clock.fixed(HOY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
		matriculaService = new MatriculaService(matriculaRepository, seccionRepository, periodoRepository,
				estudianteRepository, cursosAprobados, reloj);

		periodo = PeriodoAcademico.builder().id(1L).codigo("2027-I").inicioMatricula(LocalDate.of(2027, 3, 1))
				.finMatricula(LocalDate.of(2027, 3, 15)).finRetiro(LocalDate.of(2027, 4, 1)).maxCreditos(22).build();
		estudiante = Estudiante.builder().id(7L).codigo("E001").nombres("Ana").apellidos("Quispe")
				.usuario(new Usuario(CORREO, "hash", Rol.ESTUDIANTE)).build();
		docente = Docente.builder().id(3L).nombres("Luis").apellidos("Prado").build();

		lenient().when(estudianteRepository.findByUsuarioCorreoIgnoreCase(CORREO)).thenReturn(Optional.of(estudiante));
		lenient().when(cursosAprobados.deEstudiante(7L)).thenReturn(Set.of());
		lenient().when(matriculaRepository.findByEstudianteIdAndSeccionPeriodoIdAndEstado(7L, 1L, EstadoMatricula.ACTIVA))
				.thenAnswer(inv -> yaMatriculadas.stream()
						.map(s -> Matricula.builder().estudiante(estudiante).seccion(s).build()).toList());
		lenient().when(matriculaRepository.save(any(Matricula.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	private static Curso curso(long id, String codigo, int creditos) {
		return Curso.builder().id(id).codigo(codigo).nombre("Curso " + codigo).creditos(creditos).activo(true).build();
	}

	private Seccion seccion(long id, Curso curso, int vacantes, DiaSemana dia, String inicio, String fin) {
		Seccion seccion = Seccion.builder().id(id).codigo(curso.getCodigo() + "-A").curso(curso).periodo(periodo)
				.docente(docente).vacantes(vacantes).build();
		seccion.reemplazarHorarios(List.of(BloqueHorario.builder().diaSemana(dia)
				.horaInicio(LocalTime.parse(inicio)).horaFin(LocalTime.parse(fin)).build()));
		lenient().when(seccionRepository.findConBloqueoById(id)).thenReturn(Optional.of(seccion));
		return seccion;
	}

	@Test
	void ep07MatriculaQueCumpleTodasLasReglas() {
		seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00");
		when(matriculaRepository.countBySeccionIdAndEstado(10L, EstadoMatricula.ACTIVA)).thenReturn(29L);

		List<MatriculaResponse> matriculas = matriculaService.matricular(CORREO, List.of(10L));

		assertThat(matriculas).singleElement().satisfies(m -> {
			assertThat(m.seccionCodigo()).isEqualTo("GA101-A");
			assertThat(m.estado()).isEqualTo(EstadoMatricula.ACTIVA);
			assertThat(m.fecha().toLocalDate()).isEqualTo(HOY);
		});
	}

	@Test
	void ep08SeccionSinCupos() {
		seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00");
		when(matriculaRepository.countBySeccionIdAndEstado(10L, EstadoMatricula.ACTIVA)).thenReturn(30L);

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(10L)))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("Sección sin vacantes");
		verify(matriculaRepository, never()).save(any());
	}

	@Test
	void ep09PrerrequisitoNoAprobado() {
		Curso basico = curso(1L, "GA101", 4);
		Curso avanzado = curso(2L, "GA201", 4);
		avanzado.getPrerrequisitos().add(basico);
		seccion(20L, avanzado, 30, DiaSemana.LUNES, "08:00", "10:00");

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(20L)))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("Curso GA101 (GA101)");
	}

	@Test
	void ep09ConElPrerrequisitoAprobadoSiSeMatricula() {
		Curso basico = curso(1L, "GA101", 4);
		Curso avanzado = curso(2L, "GA201", 4);
		avanzado.getPrerrequisitos().add(basico);
		seccion(20L, avanzado, 30, DiaSemana.LUNES, "08:00", "10:00");
		when(cursosAprobados.deEstudiante(7L)).thenReturn(Set.of(1L));

		assertThat(matriculaService.matricular(CORREO, List.of(20L))).hasSize(1);
	}

	@Test
	void ep10CruceConUnCursoYaMatriculado() {
		yaMatriculadas.add(seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00"));
		seccion(20L, curso(2L, "GA102", 4), 30, DiaSemana.LUNES, "09:00", "11:00");

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(20L)))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("se cruza con Curso GA101");
	}

	@Test
	void ep10CruceEntreDosSeccionesElegidasJuntas() {
		seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.MARTES, "08:00", "10:00");
		seccion(20L, curso(2L, "GA102", 4), 30, DiaSemana.MARTES, "09:00", "11:00");

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(10L, 20L)))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("se cruza con Curso GA101");
		verify(matriculaRepository, never()).save(any());
	}

	@ParameterizedTest
	@CsvSource({"4, true", "5, false"})
	void ep11CreditosEnElLimiteYUnoPorEncima(int creditosNuevos, boolean aceptado) {
		yaMatriculadas.add(seccion(10L, curso(1L, "GA101", 18), 30, DiaSemana.LUNES, "08:00", "10:00"));
		seccion(20L, curso(2L, "GA102", creditosNuevos), 30, DiaSemana.JUEVES, "08:00", "10:00");

		if (aceptado) {
			assertThat(matriculaService.matricular(CORREO, List.of(20L))).hasSize(1);
		} else {
			assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(20L)))
					.isInstanceOf(ReglaNegocioException.class)
					.hasMessageContaining("el límite del periodo es 22");
		}
	}

	@Test
	void ep12MatriculaFueraDeFechas() {
		periodo.setFinMatricula(HOY.minusDays(1));
		seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00");

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(10L)))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("es del 01/03/2027 al 04/03/2027");
	}

	@Test
	void ca023EstudianteDesactivadoNoPuedeMatricularseAunqueTengaToken() {
		estudiante.getUsuario().desactivar();
		seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00");

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(10L)))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("desactivada");
		verify(matriculaRepository, never()).save(any());
	}

	@Test
	void debeRechazarMatriculaEnPeriodoCerrado() {
		periodo.setEstado(EstadoPeriodo.CERRADO);
		seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00");

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(10L)))
				.isInstanceOf(ReglaNegocioException.class);
	}

	@Test
	void debeRechazarOtraSeccionDelMismoCurso() {
		Curso curso = curso(1L, "GA101", 4);
		yaMatriculadas.add(seccion(10L, curso, 30, DiaSemana.LUNES, "08:00", "10:00"));
		seccion(11L, curso, 30, DiaSemana.VIERNES, "08:00", "10:00");

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(11L)))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("Ya está matriculado en el curso");
	}

	@Test
	void debeRechazarUnaSeccionDondeYaTieneMatricula() {
		seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00");
		when(matriculaRepository.findByEstudianteIdAndSeccionId(7L, 10L))
				.thenReturn(Optional.of(Matricula.builder().id(50L).estudiante(estudiante).build()));

		assertThatThrownBy(() -> matriculaService.matricular(CORREO, List.of(10L)))
				.isInstanceOf(RecursoDuplicadoException.class);
	}

	@Test
	void laOfertaMuestraCuposDisponiblesYSiYaEstaMatriculado() {
		Seccion llena = seccion(10L, curso(1L, "GA101", 4), 2, DiaSemana.LUNES, "08:00", "10:00");
		Seccion libre = seccion(20L, curso(2L, "GA102", 3), 30, DiaSemana.MARTES, "08:00", "10:00");
		yaMatriculadas.add(llena);
		when(periodoRepository.existsById(1L)).thenReturn(true);
		when(matriculaRepository.contarPorSeccion(1L, EstadoMatricula.ACTIVA))
				.thenReturn(List.<Object[]>of(new Object[] {10L, 2L}));
		when(seccionRepository.findByPeriodoIdOrderByIdAsc(1L)).thenReturn(List.of(llena, libre));

		List<OfertaSeccionResponse> oferta = matriculaService.oferta(1L, CORREO);

		assertThat(oferta).extracting(OfertaSeccionResponse::disponibles).containsExactly(0, 30);
		assertThat(oferta).extracting(OfertaSeccionResponse::matriculado).containsExactly(true, false);
	}

	private Matricula matriculaActiva(long id) {
		Matricula matricula = Matricula.builder().id(id).estudiante(estudiante)
				.seccion(seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00")).build();
		lenient().when(matriculaRepository.findByIdAndEstudianteId(id, 7L)).thenReturn(Optional.of(matricula));
		return matricula;
	}

	@Test
	void ep14RetiroDentroDelPlazoDejaLaMatriculaRetirada() {
		Matricula matricula = matriculaActiva(50L);

		MatriculaResponse respuesta = matriculaService.retirar(CORREO, 50L);

		assertThat(respuesta.estado()).isEqualTo(EstadoMatricula.RETIRADA);
		assertThat(matricula.getEstado()).isEqualTo(EstadoMatricula.RETIRADA);
		verify(matriculaRepository).save(matricula);
	}

	@Test
	void ep14RetiroElUltimoDiaDelPlazoSeAcepta() {
		periodo.setFinRetiro(HOY);
		matriculaActiva(50L);

		assertThat(matriculaService.retirar(CORREO, 50L).estado()).isEqualTo(EstadoMatricula.RETIRADA);
	}

	@Test
	void ep14RetiroConElPlazoVencidoSeRechaza() {
		periodo.setFinRetiro(HOY.minusDays(1));
		Matricula matricula = matriculaActiva(50L);

		assertThatThrownBy(() -> matriculaService.retirar(CORREO, 50L))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("venció el 04/03/2027");
		assertThat(matricula.getEstado()).isEqualTo(EstadoMatricula.ACTIVA);
		verify(matriculaRepository, never()).save(any());
	}

	@Test
	void noPuedeRetirarseDeUnaMatriculaQueNoEsSuya() {
		when(matriculaRepository.findByIdAndEstudianteId(99L, 7L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> matriculaService.retirar(CORREO, 99L))
				.isInstanceOf(RecursoNoEncontradoException.class);
	}

	@Test
	void noPuedeRetirarseDosVeces() {
		matriculaActiva(50L).retirar();

		assertThatThrownBy(() -> matriculaService.retirar(CORREO, 50L))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("Ya se retiró");
	}

	@Test
	void siVuelveAMatricularseEnLaSeccionDeLaQueSeRetiroSeReactivaLaMatricula() {
		Matricula retirada = matriculaActiva(50L);
		retirada.retirar();
		when(matriculaRepository.findByEstudianteIdAndSeccionId(7L, 10L)).thenReturn(Optional.of(retirada));

		List<MatriculaResponse> respuesta = matriculaService.matricular(CORREO, List.of(10L));

		assertThat(respuesta).extracting(MatriculaResponse::id).containsExactly(50L);
		assertThat(retirada.getEstado()).isEqualTo(EstadoMatricula.ACTIVA);
	}

	@Test
	void laOfertaIncluyeElIdDeLaMatriculaParaPoderRetirarse() {
		Seccion propia = seccion(10L, curso(1L, "GA101", 4), 30, DiaSemana.LUNES, "08:00", "10:00");
		Seccion otra = seccion(20L, curso(2L, "GA102", 3), 30, DiaSemana.MARTES, "08:00", "10:00");
		when(periodoRepository.existsById(1L)).thenReturn(true);
		when(matriculaRepository.findByEstudianteIdAndSeccionPeriodoIdAndEstado(7L, 1L, EstadoMatricula.ACTIVA))
				.thenReturn(List.of(Matricula.builder().id(50L).estudiante(estudiante).seccion(propia).build()));
		when(seccionRepository.findByPeriodoIdOrderByIdAsc(1L)).thenReturn(List.of(propia, otra));

		List<OfertaSeccionResponse> oferta = matriculaService.oferta(1L, CORREO);

		assertThat(oferta).extracting(OfertaSeccionResponse::matriculaId).containsExactly(50L, null);
	}
}
