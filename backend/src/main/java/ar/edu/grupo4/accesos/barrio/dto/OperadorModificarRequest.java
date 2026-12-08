package ar.edu.grupo4.accesos.barrio.dto;

import ar.edu.grupo4.accesos.common.validacion.FormatoNombre;
import ar.edu.grupo4.accesos.common.validacion.FormatoTelefono;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * US-16: datos que el Administrador puede cambiar de un Operador (RF-32): nombre, apellido y teléfono. No lleva
 * email: es el usuario de acceso y solo se visualiza. Si el pedido trae un email, se ignora.
 */
public record OperadorModificarRequest(
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    @Pattern(regexp = FormatoNombre.REGEX, message = FormatoNombre.MENSAJE)
    String nombre,

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
    @Pattern(regexp = FormatoNombre.REGEX, message = FormatoNombre.MENSAJE)
    String apellido,

    @NotBlank(message = "El teléfono es obligatorio")
    @Size(max = 30, message = "El teléfono no puede superar los 30 caracteres")
    @Pattern(regexp = FormatoTelefono.REGEX, message = FormatoTelefono.MENSAJE)
    String telefono
) {}
