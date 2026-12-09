package edu.upc.sistemas.edumatricula.matricula.infraestructura;

import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;
import edu.upc.sistemas.edumatricula.matricula.dominio.EstadoMatricula;
import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MatriculaRepository extends JpaRepository<Matricula, Long> {

    @EntityGraph(attributePaths = { "seccion", "seccion.curso" })
    List<Matricula> findByEstudianteIdAndSeccionPeriodoIdAndEstado(Long estudianteId, Long periodoId,
            EstadoMatricula estado);

    @EntityGraph(attributePaths = {"seccion", "seccion.curso", "seccion.docente", "seccion.periodo", "seccion.horarios"})
    List<Matricula> findByEstudianteIdAndEstadoAndSeccionPeriodoEstado(
            Long estudianteId,
            EstadoMatricula estadoMatricula,
            EstadoPeriodo estadoPeriodo
    );

    Optional<Matricula> findByEstudianteIdAndSeccionId(Long estudianteId, Long seccionId);

    @EntityGraph(attributePaths = {"seccion", "seccion.curso", "seccion.periodo"})
    Optional<Matricula> findByIdAndEstudianteId(Long id, Long estudianteId);

    long countBySeccionIdAndEstado(Long seccionId, EstadoMatricula estado);

    @Query("select m.seccion.id, count(m) from Matricula m "
            + "where m.seccion.periodo.id = :periodoId and m.estado = :estado group by m.seccion.id")
    List<Object[]> contarPorSeccion(Long periodoId, EstadoMatricula estado);

    @EntityGraph(attributePaths = { "estudiante" })
    List<Matricula> findBySeccionIdAndEstadoOrderByIdAsc(
            Long seccionId,
            EstadoMatricula estado);
}
