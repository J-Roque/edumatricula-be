package edu.upc.sistemas.edumatricula.matricula.interfaces.rest;

import edu.upc.sistemas.edumatricula.matricula.aplicacion.MatriculaService;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.MatriculaRequest;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.MatriculaResponse;
import edu.upc.sistemas.edumatricula.matricula.interfaces.rest.dto.OfertaSeccionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ESTUDIANTE')")
@Tag(name = "Matrícula", description = "Oferta del periodo y matrícula del estudiante")
public class MatriculaController {

    private final MatriculaService matriculaService;

    @GetMapping("/periodos/{id}/oferta")
    @Operation(summary = "Ver las secciones del periodo con sus cupos disponibles")
    public ResponseEntity<List<OfertaSeccionResponse>> oferta(@PathVariable Long id, Authentication sesion) {
        return ResponseEntity.ok(matriculaService.oferta(id, sesion.getName()));
    }

    @PostMapping("/matriculas")
    @Operation(summary = "Matricularse en una o varias secciones del periodo")
    public ResponseEntity<List<MatriculaResponse>> matricular(@Valid @RequestBody MatriculaRequest request,
                                                              Authentication sesion) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(matriculaService.matricular(sesion.getName(), request.seccionIds()));
    }

    @PatchMapping("/matriculas/{id}/retiro")
    @Operation(summary = "Retirarse de una sección dentro del plazo de retiro del periodo")
    public ResponseEntity<MatriculaResponse> retirar(@PathVariable Long id, Authentication sesion) {
        return ResponseEntity.ok(matriculaService.retirar(sesion.getName(), id));
    }
}
