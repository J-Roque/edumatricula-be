package edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto;

public record DocenteResponse(
        Long id,
        String nombres,
        String apellidos,
        String especialidad,
        String correo,
        String telefono,
        String correo_per,
        Boolean activo
) {}