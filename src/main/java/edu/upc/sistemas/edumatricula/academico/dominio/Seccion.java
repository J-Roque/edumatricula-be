package edu.upc.sistemas.edumatricula.academico.dominio;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "seccion", uniqueConstraints = @UniqueConstraint(columnNames = {"periodo_id", "codigo"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Seccion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "periodo_id", nullable = false)
    private PeriodoAcademico periodo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "docente_id", nullable = false)
    private Docente docente;

    @Column(nullable = false, length = 20)
    private String codigo;

    @Column(nullable = false)
    private Integer vacantes;

    @Column(length = 30)
    private String aula;

    @Version
    private Long version;

    @OneToMany(mappedBy = "seccion", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BloqueHorario> horarios = new ArrayList<>();

    public void reemplazarHorarios(List<BloqueHorario> nuevos) {
        horarios.clear();
        nuevos.forEach(bloque -> {
            bloque.setSeccion(this);
            horarios.add(bloque);
        });
    }

    public boolean seCruzaCon(Seccion otra) {
        return horarios.stream().anyMatch(propio -> otra.getHorarios().stream().anyMatch(propio::seCruzaCon));
    }
}
