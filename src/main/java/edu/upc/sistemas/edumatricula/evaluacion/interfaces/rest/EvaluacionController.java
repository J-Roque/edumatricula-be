package edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest;

import edu.upc.sistemas.edumatricula.evaluacion.aplicacion.EvaluacionService;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.EvaluacionResponse;
import edu.upc.sistemas.edumatricula.evaluacion.interfaces.rest.dto.RegistroEvaluacionesRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/secciones/{id}/evaluaciones")
@RequiredArgsConstructor
public class EvaluacionController {

    private final EvaluacionService evaluacionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<EvaluacionResponse> registrar(
            @PathVariable("id") Long seccionId,
            @Valid @RequestBody RegistroEvaluacionesRequest request,
            Authentication sesion) {
        return evaluacionService.registrarEvaluaciones(
                seccionId,
                sesion.getName(),
                request);
    }
}