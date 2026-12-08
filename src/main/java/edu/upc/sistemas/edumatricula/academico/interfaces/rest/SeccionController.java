package edu.upc.sistemas.edumatricula.academico.interfaces.rest;

import edu.upc.sistemas.edumatricula.academico.aplicacion.SeccionService;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.SeccionRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.SeccionResponse;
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
@RequestMapping("/api/secciones")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SECRETARIA')")
@Tag(name = "Secciones", description = "Secciones del periodo con docente, vacantes y horario")
public class SeccionController {

    private final SeccionService seccionService;

    @GetMapping
    @Operation(summary = "Listar secciones, opcionalmente de un periodo")
    public ResponseEntity<List<SeccionResponse>> listar(@RequestParam(required = false) Long periodoId) {
        return ResponseEntity.ok(seccionService.listar(periodoId));
    }

    @PostMapping
    @Operation(summary = "Registrar una sección con su horario")
    public ResponseEntity<SeccionResponse> crear(@Valid @RequestBody SeccionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(seccionService.registrar(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar una sección y su horario")
    public ResponseEntity<SeccionResponse> actualizar(@PathVariable Long id, @Valid @RequestBody SeccionRequest request) {
        return ResponseEntity.ok(seccionService.actualizar(id, request));
    }
}
