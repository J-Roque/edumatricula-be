package edu.upc.sistemas.edumatricula.academico.interfaces.rest;

import edu.upc.sistemas.edumatricula.academico.aplicacion.EstudianteService;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CambiarEstadoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.EstudianteRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.EstudianteResponse;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.HorarioEstudianteResponse;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.EstudianteNotasResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/estudiantes")
@RequiredArgsConstructor
@Tag(name = "Estudiantes", description = "Gestión de estudiantes")
public class EstudianteController {

    private final EstudianteService estudianteService;

    @GetMapping
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Listar todos los estudiantes")
    public ResponseEntity<List<EstudianteResponse>> listar() {
        return ResponseEntity.ok(estudianteService.listarTodos());
    }

    @PostMapping
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Registrar un nuevo estudiante con su usuario")
    public ResponseEntity<EstudianteResponse> crear(@Valid @RequestBody EstudianteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(estudianteService.registrar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Actualizar datos de un estudiante")
    public ResponseEntity<EstudianteResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody EstudianteRequest request) {
        return ResponseEntity.ok(estudianteService.actualizar(id, request));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Activar o desactivar un estudiante")
    public ResponseEntity<EstudianteResponse> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoRequest request) {
        return ResponseEntity.ok(estudianteService.cambiarEstado(id, request.activo()));
    }

    @GetMapping("/me/horario")
    @Operation(summary = "Estudiante visualiza su horario")
    public ResponseEntity<HorarioEstudianteResponse> obtenerMiHorario(Authentication authentication) {
        return ResponseEntity.ok(estudianteService.obtenerMiHorario(authentication.getName()));
    }
    @GetMapping("/me/notas")
    @Operation(summary = "Estudiante Visualiza sus notas")
    public ResponseEntity<EstudianteNotasResponse> obtenerMisNotas(Authentication authentication) {
        return ResponseEntity.ok(estudianteService.obtenerMisNotas(authentication.getName()));
    }
}