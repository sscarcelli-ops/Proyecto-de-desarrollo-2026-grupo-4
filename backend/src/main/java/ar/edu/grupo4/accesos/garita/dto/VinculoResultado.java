package ar.edu.grupo4.accesos.garita.dto;

/**
 * Representa un vínculo laboral encontrado al buscar por DNI.
 * Un trabajador puede tener múltiples vínculos (Empresa + Monotributista propio).
 * Cada Empresa o Monotributista carga sus propios datos del trabajador (RN-11), así que el nombre, el apellido
 * y la foto se informan por vínculo: la garita muestra los del vínculo elegido y no los mezcla (US-37 CA-3).
 */
public record VinculoResultado(
        Long trabajadorId,
        Long perfilId,
        /** Razón social o "Juan Pérez (Monotributista)" */
        String nombreVinculo,
        /** EMPRESA o MONOTRIBUTISTA */
        String tipo,
        /** Nombre del trabajador tal como lo cargó este vínculo */
        String nombre,
        /** Apellido del trabajador tal como lo cargó este vínculo */
        String apellido,
        /** true si este vínculo cargó una foto; se descarga con GET /api/garita/foto */
        boolean tieneFoto
) {}
