package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest;

import edu.upc.sistemas.edumatricula.evaluacion.aplicacion.NotaService;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.NotaResponse;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.NotasSeccionResponse;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.RegistroNotasRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/secciones/{id}/notas")
@RequiredArgsConstructor
public class NotaController {

    private final NotaService notaService;

    @GetMapping
    public NotasSeccionResponse consultar(
            @PathVariable("id") Long seccionId,
            Authentication sesion) {
        return notaService.consultarNotas(
                seccionId,
                sesion.getName());
    }

    @PutMapping
    public List<NotaResponse> registrar(
            @PathVariable("id") Long seccionId,
            @Valid @RequestBody RegistroNotasRequest request,
            Authentication sesion) {
        return notaService.registrarNotas(
                seccionId,
                sesion.getName(),
                request);
    }
}