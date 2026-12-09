package edu.upc.sistemas.edumatricula.academico.interfaces.rest;

import edu.upc.sistemas.edumatricula.academico.aplicacion.CursoService;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CursoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CursoResponse;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.PrerrequisitoRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cursos")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SECRETARIA')")
@Tag(name = "Cursos", description = "Gestión de cursos (unidades didácticas) y prerrequisitos")
public class CursoController {

    private final CursoService cursoService;

    @GetMapping
    @Operation(summary = "Listar todos los cursos")
    public ResponseEntity<List<CursoResponse>> listar() {
        return ResponseEntity.ok(cursoService.listarTodos());
    }

    @PostMapping
    @Operation(summary = "Registrar un nuevo curso")
    public ResponseEntity<CursoResponse> crear(@Valid @RequestBody CursoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cursoService.registrar(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un curso existente")
    public ResponseEntity<CursoResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody CursoRequest request) {
        return ResponseEntity.ok(cursoService.actualizar(id, request));
    }

    @PostMapping("/{id}/prerrequisitos")
    @Operation(summary = "Asignar un curso prerrequisito a un curso")
    public ResponseEntity<CursoResponse> asignarPrerrequisito(
            @PathVariable Long id,
            @Valid @RequestBody PrerrequisitoRequest request) {
        return ResponseEntity.ok(cursoService.asignarPrerrequisito(id, request.prerrequisitoId()));
    }
}
