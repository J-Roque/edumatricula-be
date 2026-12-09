package edu.upc.sistemas.edumatricula.evaluacion.dominio;

import edu.upc.sistemas.edumatricula.matricula.dominio.Matricula;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "nota", uniqueConstraints = @UniqueConstraint(columnNames = { "matricula_id",
        "evaluacion_id" }), check = @CheckConstraint(name = "ck_nota_valor", constraint = "valor BETWEEN 0 AND 20"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Nota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    private Matricula matricula;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluacion_id", nullable = false)
    private Evaluacion evaluacion;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal valor;
}