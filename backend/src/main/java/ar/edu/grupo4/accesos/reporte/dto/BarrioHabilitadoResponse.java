package ar.edu.grupo4.accesos.reporte.dto;

import ar.edu.grupo4.accesos.barrio.Barrio;
import ar.edu.grupo4.accesos.ubicacion.Localidad;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * US-30: barrio privado donde la Empresa o el Monotributista está habilitado para operar.
 * La ubicación va separada como en {@code BarrioResponse} para mostrar "Provincia, Localidad";
 * es null solo en barrios anteriores a T-11 que no coincidieron con el catálogo.
 */
public record BarrioHabilitadoResponse(
    Long id,
    String nombre,
    @Schema(types = {"string", "null"}) String provincia,
    @Schema(types = {"string", "null"}) String localidad,
    String direccion
) {
    public static BarrioHabilitadoResponse from(Barrio barrio) {
        Localidad l = barrio.getLocalidad();
        return new BarrioHabilitadoResponse(
            barrio.getId(),
            barrio.getNombre(),
            l == null ? null : l.getProvincia().getNombre(),
            l == null ? null : l.getNombre(),
            barrio.getDireccion()
        );
    }
}
