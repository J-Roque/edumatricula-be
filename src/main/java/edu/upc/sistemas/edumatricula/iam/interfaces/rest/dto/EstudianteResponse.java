package edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto;

public record EstudianteResponse(
        Long id,
        String codigo,
        String nombres,
        String apellidos,
        String dni,
        String email,
        String carrera,
        String telefono,
        String correo_per,
        Boolean activo
) {}
