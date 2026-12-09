package edu.upc.sistemas.edumatricula.academico.interfaces.rest;

import edu.upc.sistemas.edumatricula.academico.aplicacion.PeriodoService;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.PeriodoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.PeriodoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/periodos")
@RequiredArgsConstructor
@Tag(name = "Periodos", description = "Periodos académicos con fechas de matrícula, retiro y límite de créditos")
public class PeriodoController {

    private final PeriodoService periodoService;

    @GetMapping
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Listar los periodos académicos")
    public ResponseEntity<List<PeriodoResponse>> listar() {
        return ResponseEntity.ok(periodoService.listarTodos());
    }

    @GetMapping("/vigente")
    @PreAuthorize("hasRole('ESTUDIANTE')")
    @Operation(summary = "Obtener el periodo con matrícula abierta hoy")
    public ResponseEntity<PeriodoResponse> vigente() {
        return ResponseEntity.ok(periodoService.vigente());
    }

    @PostMapping
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Registrar un periodo académico")
    public ResponseEntity<PeriodoResponse> crear(@Valid @RequestBody PeriodoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(periodoService.registrar(request));
    }
}
