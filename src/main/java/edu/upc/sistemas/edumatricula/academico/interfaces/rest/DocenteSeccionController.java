package edu.upc.sistemas.edumatricula.academico.interfaces.rest;

import edu.upc.sistemas.edumatricula.academico.aplicacion.SeccionService;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.SeccionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/docentes/me")
@RequiredArgsConstructor
@PreAuthorize("hasRole('DOCENTE')")
@Tag(name = "Docente", description = "Datos del docente que inició sesión")
public class DocenteSeccionController {

    private final SeccionService seccionService;

    @GetMapping("/secciones")
    @Operation(summary = "Listar las secciones asignadas al docente")
    public List<SeccionResponse> misSecciones(Authentication sesion) {
        return seccionService.listarDelDocente(sesion.getName());
    }
}
