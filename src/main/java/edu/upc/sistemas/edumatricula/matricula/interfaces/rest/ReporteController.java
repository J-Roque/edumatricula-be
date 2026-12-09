package edu.upc.sistemas.edumatricula.matricula.interfaces.rest;

import edu.upc.sistemas.edumatricula.matricula.aplicacion.ReporteService;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.ReporteMatriculadosResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SECRETARIA')")
@Tag(name = "Reportes", description = "Reporte de matriculados por sección")
public class ReporteController {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final ReporteService reporteService;

    @GetMapping("/matriculados")
    @Operation(summary = "Vacantes, matriculados y ocupación de cada sección del periodo; con formato=csv lo descarga")
    public ResponseEntity<?> matriculados(@RequestParam Long periodoId,
                                          @RequestParam(required = false) Long cursoId,
                                          @RequestParam(required = false) Long docenteId,
                                          @RequestParam(defaultValue = "json") String formato) {
        ReporteMatriculadosResponse reporte = reporteService.matriculados(periodoId, cursoId, docenteId);
        if (!"csv".equalsIgnoreCase(formato)) {
            return ResponseEntity.ok(reporte);
        }
        byte[] contenido = ("﻿" + reporteService.aCsv(reporte)).getBytes(StandardCharsets.UTF_8);
        String archivo = "matriculados-" + reporte.periodoCodigo() + ".csv";
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(archivo).build().toString())
                .body(contenido);
    }
}
