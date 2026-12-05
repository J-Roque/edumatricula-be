package edu.upc.sistemas.edumatricula.iam.aplicacion;

import edu.upc.sistemas.edumatricula.iam.dominio.Rol;

/**
 * Resultado de un inicio de sesión correcto: el token y el rol del usuario.
 */
public record SesionIniciada(String token, Rol rol) {
}
