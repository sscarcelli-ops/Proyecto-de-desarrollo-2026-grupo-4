package ar.edu.grupo4.accesos.common.validacion;

/**
 * Formato del nombre y el apellido de una persona (Operador, Guardia, trabajador, Monotributista), el mismo en todos
 * los DTO que los reciben:
 *
 *     String nombre;  // con @Pattern(regexp = FormatoNombre.REGEX, message = FormatoNombre.MENSAJE)
 *
 * Letras de cualquier idioma (con acentos, diéresis y ñ), espacios, apóstrofe, punto y guion, con al menos una letra
 * (ej. "María José", "O'Connor", "Pérez-Gil"). Vacío pasa: lo controla @NotBlank cuando es obligatorio. El largo lo
 * controla @Size. El frontend usa la misma regla (shared/lib/nombre.ts).
 */
public final class FormatoNombre {

    public static final String REGEX = "^\\s*$|^(?=.*\\p{L})[\\p{L}\\p{M}\\s'’.-]+$";

    public static final String MENSAJE = "Usá solo letras, espacios, apóstrofe, punto o guion";

    private FormatoNombre() {
    }

    /**
     * Texto como se guarda: sin espacios al principio ni al final, y los espacios seguidos del medio quedan en uno
     * ("Juan     Pérez" → "Juan Pérez"). Se usa en nombres y apellidos, razón social y nombre de barrio.
     */
    public static String normalizar(String texto) {
        return texto == null ? null : texto.strip().replaceAll("\\s+", " ");
    }
}
