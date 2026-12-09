package edu.upc.sistemas.edumatricula.academico.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class BloqueHorarioTest {

	private static BloqueHorario bloque(DiaSemana dia, String inicio, String fin) {
		return BloqueHorario.builder()
				.diaSemana(dia)
				.horaInicio(LocalTime.parse(inicio))
				.horaFin(LocalTime.parse(fin))
				.build();
	}

	@Test
	void seCruzaCuandoLasHorasSeSuperponenElMismoDia() {
		assertThat(bloque(DiaSemana.LUNES, "08:00", "10:00").seCruzaCon(bloque(DiaSemana.LUNES, "09:00", "11:00")))
				.isTrue();
	}

	@Test
	void seCruzaCuandoUnBloqueContieneAlOtro() {
		assertThat(bloque(DiaSemana.MARTES, "08:00", "12:00").seCruzaCon(bloque(DiaSemana.MARTES, "09:00", "10:00")))
				.isTrue();
	}

	@Test
	void noSeCruzaCuandoUnoTerminaAntesDeQueEmpieceElOtro() {
		assertThat(bloque(DiaSemana.LUNES, "08:00", "10:00").seCruzaCon(bloque(DiaSemana.LUNES, "10:00", "12:00")))
				.isFalse();
	}

	@Test
	void noSeCruzaEnDiasDistintos() {
		assertThat(bloque(DiaSemana.LUNES, "08:00", "10:00").seCruzaCon(bloque(DiaSemana.MIERCOLES, "08:00", "10:00")))
				.isFalse();
	}
}
