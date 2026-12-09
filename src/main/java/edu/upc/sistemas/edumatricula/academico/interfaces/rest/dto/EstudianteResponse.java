package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

public record EstudianteResponse(
        Long id,
        String codigo,
        String nombres,
        String apellidos,
        String dni,
        String correo,
        String carrera,
        Boolean activo
) {}
