package edu.upc.sistemas.edumatricula.academico.interfaces.rest;

import edu.upc.sistemas.edumatricula.academico.aplicacion.DocenteService;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.CambiarEstadoRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.DocenteRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.DocenteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/docentes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SECRETARIA')")
@Tag(name = "Docentes", description = "Gestión de docentes vinculados a cuentas de usuario")
public class DocenteController {

    private final DocenteService docenteService;

    @GetMapping
    @Operation(summary = "Listar todos los docentes")
    public ResponseEntity<List<DocenteResponse>> listar() {
        return ResponseEntity.ok(docenteService.listarTodos());
    }

    @PostMapping
    @Operation(summary = "Registrar un docente y crear su usuario DOCENTE")
    public ResponseEntity<DocenteResponse> crear(@Valid @RequestBody DocenteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(docenteService.registrar(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar datos de un docente")
    public ResponseEntity<DocenteResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody DocenteRequest request) {
        return ResponseEntity.ok(docenteService.actualizar(id, request));
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o desactivar un docente (valida que no tenga secciones abiertas)")
    public ResponseEntity<DocenteResponse> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoRequest request) {
        return ResponseEntity.ok(docenteService.cambiarEstado(id, request.activo()));
    }
}