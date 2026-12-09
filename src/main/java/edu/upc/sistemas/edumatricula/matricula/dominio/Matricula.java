package edu.upc.sistemas.edumatricula.matricula.dominio;

import edu.upc.sistemas.edumatricula.academico.dominio.Estudiante;
import edu.upc.sistemas.edumatricula.academico.dominio.Seccion;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "matricula", uniqueConstraints = @UniqueConstraint(columnNames = {"estudiante_id", "seccion_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Matricula {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id", nullable = false)
    private Estudiante estudiante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seccion_id", nullable = false)
    private Seccion seccion;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoMatricula estado = EstadoMatricula.ACTIVA;

    public boolean estaActiva() {
        return estado == EstadoMatricula.ACTIVA;
    }

    public void retirar() {
        this.estado = EstadoMatricula.RETIRADA;
    }

    public void reactivar(LocalDateTime fecha) {
        this.estado = EstadoMatricula.ACTIVA;
        this.fecha = fecha;
    }
}
