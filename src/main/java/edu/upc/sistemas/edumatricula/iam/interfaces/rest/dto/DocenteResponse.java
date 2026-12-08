package edu.upc.sistemas.edumatricula.iam.interfaces.rest.dto;

public record DocenteResponse(
        Long id,
        String nombres,
        String apellidos,
        String especialidad,
        String email,
        String telefono,
        String correo_per,
        Boolean activo
) {}