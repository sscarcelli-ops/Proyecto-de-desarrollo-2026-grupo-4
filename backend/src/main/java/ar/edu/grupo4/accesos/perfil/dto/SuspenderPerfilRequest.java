package ar.edu.grupo4.accesos.perfil.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * US-21: suspender una Empresa o Monotributista aprobado. El motivo es opcional (RF-06): si viene, se guarda y se
 * muestra en el detalle del perfil.
 */
public record SuspenderPerfilRequest(
    @Schema(types = {"string", "null"})
    @Size(max = 500, message = "El motivo de suspensión no puede superar los 500 caracteres")
    String motivo
) {}
