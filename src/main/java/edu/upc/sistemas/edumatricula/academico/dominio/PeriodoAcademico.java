package edu.upc.sistemas.edumatricula.academico.dominio;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "periodo_academico")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PeriodoAcademico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(name = "inicio_matricula", nullable = false)
    private LocalDate inicioMatricula;

    @Column(name = "fin_matricula", nullable = false)
    private LocalDate finMatricula;

    @Column(name = "fin_retiro", nullable = false)
    private LocalDate finRetiro;

    @Column(name = "max_creditos", nullable = false)
    private Integer maxCreditos;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoPeriodo estado = EstadoPeriodo.ABIERTO;
}
