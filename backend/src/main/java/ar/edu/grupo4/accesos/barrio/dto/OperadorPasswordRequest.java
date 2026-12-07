package ar.edu.grupo4.accesos.barrio.dto;

import ar.edu.grupo4.accesos.common.security.PasswordSegura;

/**
 * US-17 (RF-07, RNF-09): contraseña nueva que el Administrador le define a un Operador. Cumple la política de
 * contraseñas (US-44): @PasswordSegura ya rechaza vacía, corta, sin mayúscula, minúscula o número, y de más de 72 bytes.
 */
public record OperadorPasswordRequest(
    @PasswordSegura
    String password
) {}
