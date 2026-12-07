package ar.edu.grupo4.accesos.garita.dto;

import java.util.List;

/**
 * Resultado completo de la búsqueda por DNI (US-37).
 *
 * @param nombre          nombre del trabajador según el primer vínculo de la lista
 * @param apellido        apellido del trabajador según el primer vínculo de la lista
 * @param dni             DNI buscado
 * @param tieneFoto       true si el primer vínculo de la lista tiene foto; cada vínculo informa la suya
 * @param vinculosBusqueda lista de vínculos laborales encontrados para ese DNI, cada uno con sus datos y su foto
 * @param ingresoActivo   ingreso activo detectado (puede ser null)
 */
public record BusquedaDniResponse(
        String nombre,
        String apellido,
        String dni,
        boolean tieneFoto,
        List<VinculoResultado> vinculosBusqueda,
        IngresoActivoInfo ingresoActivo
) {}
