package edu.upc.sistemas.edumatricula.academico.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.upc.sistemas.edumatricula.academico.dominio.*;
import edu.upc.sistemas.edumatricula.academico.infraestructura.CursoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.DocenteRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.PeriodoAcademicoRepository;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.BloqueHorarioDTO;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.SeccionRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.SeccionResponse;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.excepcion.ReglaNegocioException;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SeccionServiceTest {

	@Mock
	private SeccionRepository seccionRepository;

	@Mock
	private PeriodoAcademicoRepository periodoRepository;

	@Mock
	private CursoRepository cursoRepository;

	@Mock
	private DocenteRepository docenteRepository;

	@InjectMocks
	private SeccionService seccionService;

	private PeriodoAcademico periodo;
	private Curso curso;
	private Docente docente;

	@BeforeEach
	void prepararDatos() {
		periodo = PeriodoAcademico.builder().id(1L).codigo("2027-I").inicioMatricula(LocalDate.of(2027, 3, 1))
				.finMatricula(LocalDate.of(2027, 3, 15)).finRetiro(LocalDate.of(2027, 4, 1)).maxCreditos(22).build();
		curso = Curso.builder().id(2L).codigo("GA101").nombre("Cocina básica").creditos(4).activo(true).build();
		docente = Docente.builder().id(3L).nombres("Luis").apellidos("Prado")
				.usuario(new Usuario("luis@edumatricula.local", "hash", Rol.DOCENTE)).build();
	}

	private static BloqueHorarioDTO bloque(DiaSemana dia, String inicio, String fin) {
		return new BloqueHorarioDTO(dia, LocalTime.parse(inicio), LocalTime.parse(fin));
	}

	private static SeccionRequest solicitud(BloqueHorarioDTO... horarios) {
		return new SeccionRequest(1L, 2L, 3L, "ga101-a", 30, "Aula 201", List.of(horarios));
	}

	private void encontrarDatos() {
		when(periodoRepository.findById(1L)).thenReturn(Optional.of(periodo));
		when(cursoRepository.findById(2L)).thenReturn(Optional.of(curso));
		when(docenteRepository.findById(3L)).thenReturn(Optional.of(docente));
	}

	private Seccion seccionExistente(Long id, String codigo, DiaSemana dia, String inicio, String fin) {
		Seccion seccion = Seccion.builder().id(id).codigo(codigo).periodo(periodo).curso(curso).docente(docente)
				.vacantes(25).build();
		seccion.reemplazarHorarios(List.of(BloqueHorario.builder().diaSemana(dia)
				.horaInicio(LocalTime.parse(inicio)).horaFin(LocalTime.parse(fin)).build()));
		return seccion;
	}

	@Test
	void debeRegistrarLaSeccionConSuHorario() {
		encontrarDatos();
		when(seccionRepository.findByDocenteIdAndPeriodoId(3L, 1L)).thenReturn(List.of());
		when(seccionRepository.save(any(Seccion.class))).thenAnswer(inv -> inv.getArgument(0));

		SeccionResponse seccion = seccionService.registrar(
				solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"), bloque(DiaSemana.MIERCOLES, "08:00", "10:00")));

		assertThat(seccion.codigo()).isEqualTo("GA101-A");
		assertThat(seccion.docenteNombre()).isEqualTo("Luis Prado");
		assertThat(seccion.vacantes()).isEqualTo(30);
		assertThat(seccion.horarios()).hasSize(2);
	}

	@Test
	void debeRechazarAlDocenteConOtraSeccionQueSeCruza() {
		encontrarDatos();
		when(seccionRepository.findByDocenteIdAndPeriodoId(3L, 1L))
				.thenReturn(List.of(seccionExistente(9L, "GA102-A", DiaSemana.LUNES, "09:00", "11:00")));

		assertThatThrownBy(() -> seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("GA102-A");
		verify(seccionRepository, never()).save(any());
	}

	@Test
	void debePermitirAlDocenteOtraSeccionSinCruce() {
		encontrarDatos();
		when(seccionRepository.findByDocenteIdAndPeriodoId(3L, 1L))
				.thenReturn(List.of(seccionExistente(9L, "GA102-A", DiaSemana.LUNES, "10:00", "12:00")));
		when(seccionRepository.save(any(Seccion.class))).thenAnswer(inv -> inv.getArgument(0));

		SeccionResponse seccion = seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00")));

		assertThat(seccion.codigo()).isEqualTo("GA101-A");
	}

	@Test
	void alActualizarNoDebeCompararLaSeccionConsigoMisma() {
		Seccion actual = seccionExistente(5L, "GA101-A", DiaSemana.LUNES, "08:00", "10:00");
		when(seccionRepository.findById(5L)).thenReturn(Optional.of(actual));
		encontrarDatos();
		when(seccionRepository.findByDocenteIdAndPeriodoId(3L, 1L)).thenReturn(List.of(actual));
		when(seccionRepository.save(any(Seccion.class))).thenAnswer(inv -> inv.getArgument(0));

		SeccionResponse seccion = seccionService.actualizar(5L, solicitud(bloque(DiaSemana.LUNES, "08:00", "11:00")));

		assertThat(seccion.horarios()).containsExactly(bloque(DiaSemana.LUNES, "08:00", "11:00"));
	}

	@Test
	void debeRechazarUnBloqueQueTerminaAntesDeEmpezar() {
		encontrarDatos();

		assertThatThrownBy(() -> seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "10:00", "08:00"))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("hora de fin");
	}

	@Test
	void debeRechazarBloquesDeLaMismaSeccionQueSeCruzan() {
		encontrarDatos();

		assertThatThrownBy(() -> seccionService.registrar(
				solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"), bloque(DiaSemana.LUNES, "09:00", "11:00"))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("se cruzan entre sí");
	}

	@Test
	void debeRechazarUnDocenteInactivo() {
		docente.getUsuario().desactivar();
		encontrarDatos();

		assertThatThrownBy(() -> seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("inactivo");
	}

	@Test
	void debeRechazarUnCursoInactivo() {
		curso.setActivo(false);
		when(periodoRepository.findById(1L)).thenReturn(Optional.of(periodo));
		when(cursoRepository.findById(2L)).thenReturn(Optional.of(curso));

		assertThatThrownBy(() -> seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("GA101");
	}

	@Test
	void debeRechazarUnPeriodoCerrado() {
		periodo.setEstado(EstadoPeriodo.CERRADO);
		when(periodoRepository.findById(1L)).thenReturn(Optional.of(periodo));

		assertThatThrownBy(() -> seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"))))
				.isInstanceOf(ReglaNegocioException.class)
				.hasMessageContaining("cerrado");
	}

	@Test
	void debeRechazarUnCodigoDeSeccionRepetidoEnElPeriodo() {
		when(seccionRepository.existsByPeriodoIdAndCodigoIgnoreCase(1L, "GA101-A")).thenReturn(true);

		assertThatThrownBy(() -> seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"))))
				.isInstanceOf(RecursoDuplicadoException.class);
	}

	@Test
	void debeAvisarCuandoElCursoNoExiste() {
		when(periodoRepository.findById(1L)).thenReturn(Optional.of(periodo));
		when(cursoRepository.findById(2L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> seccionService.registrar(solicitud(bloque(DiaSemana.LUNES, "08:00", "10:00"))))
				.isInstanceOf(RecursoNoEncontradoException.class);
	}

	@Test
	void elDocenteVeSoloSusSecciones() {
		Seccion propia = Seccion.builder().id(7L).codigo("GA101-A").periodo(periodo).curso(curso).docente(docente)
				.vacantes(30).aula("Taller 1").build();
		propia.reemplazarHorarios(List.of());
		when(seccionRepository.findByDocenteUsuarioCorreoIgnoreCaseOrderByIdAsc("luis@edumatricula.local"))
				.thenReturn(List.of(propia));

		List<SeccionResponse> secciones = seccionService.listarDelDocente("luis@edumatricula.local");

		assertThat(secciones).extracting(SeccionResponse::codigo).containsExactly("GA101-A");
		assertThat(secciones.get(0).cursoNombre()).isEqualTo("Cocina básica");
	}
}
