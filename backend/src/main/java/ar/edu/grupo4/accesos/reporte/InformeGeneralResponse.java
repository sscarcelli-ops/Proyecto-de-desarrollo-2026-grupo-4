package ar.edu.grupo4.accesos.reporte;

/**
 * US-22 (RI-04): totales de la plataforma para el Inicio del Administrador. Cada bloque suma su total, así el
 * frontend arma las barras de proporción sin hacer cuentas. Los bloques terminan en Response para que el contrato de
 * Swagger marque todos sus campos como obligatorios (OpenApiConfig).
 */
public record InformeGeneralResponse(BarriosResponse barrios, PerfilesResponse perfiles, OperadoresResponse operadores) {

    /** Activos + inactivos = total. Sin Operador es una parte de los inactivos (RN-10: un barrio activo siempre tiene Operador). */
    public record BarriosResponse(long total, long activos, long inactivos, long sinOperador) {
    }

    /** Por estado (suman el total) y por tipo (también suman el total). */
    public record PerfilesResponse(long total, long pendientes, long aprobados, long rechazados, long suspendidos,
                                   long empresas, long monotributistas) {
    }

    /** Disponibles: sin barrio asignado (RF-31). */
    public record OperadoresResponse(long total, long disponibles) {
    }
}
