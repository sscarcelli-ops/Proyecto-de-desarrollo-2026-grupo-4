package ar.edu.grupo4.accesos.reporte;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * US-22 (RI-04): conteos de solo lectura. Una consulta por tabla, con COUNT(*) FILTER (WHERE ...) de PostgreSQL:
 * recorre la tabla una sola vez y cuenta cada estado en su propia columna. No recibe datos del pedido, así que no hay
 * parámetros que inyectar.
 */
@Repository
@RequiredArgsConstructor
public class InformeGeneralRepository {

    private final JdbcTemplate jdbc;

    public InformeGeneralResponse.BarriosResponse contarBarrios() {
        return jdbc.queryForObject("""
            SELECT COUNT(*)                                                    AS total,
                   COUNT(*) FILTER (WHERE estado = 'ACTIVO')                   AS activos,
                   COUNT(*) FILTER (WHERE estado = 'INACTIVO')                 AS inactivos,
                   COUNT(*) FILTER (WHERE operador_id IS NULL)                 AS sin_operador
            FROM barrio
            """,
            (rs, i) -> new InformeGeneralResponse.BarriosResponse(
                rs.getLong("total"), rs.getLong("activos"), rs.getLong("inactivos"), rs.getLong("sin_operador")));
    }

    public InformeGeneralResponse.PerfilesResponse contarPerfiles() {
        return jdbc.queryForObject("""
            SELECT COUNT(*)                                                    AS total,
                   COUNT(*) FILTER (WHERE estado = 'PENDIENTE')                AS pendientes,
                   COUNT(*) FILTER (WHERE estado = 'APROBADO')                 AS aprobados,
                   COUNT(*) FILTER (WHERE estado = 'RECHAZADO')                AS rechazados,
                   COUNT(*) FILTER (WHERE estado = 'SUSPENDIDO')               AS suspendidos,
                   COUNT(*) FILTER (WHERE tipo = 'EMPRESA')                    AS empresas,
                   COUNT(*) FILTER (WHERE tipo = 'MONOTRIBUTISTA')             AS monotributistas
            FROM perfil
            """,
            (rs, i) -> new InformeGeneralResponse.PerfilesResponse(
                rs.getLong("total"), rs.getLong("pendientes"), rs.getLong("aprobados"), rs.getLong("rechazados"),
                rs.getLong("suspendidos"), rs.getLong("empresas"), rs.getLong("monotributistas")));
    }

    /** Disponible = ningún barrio lo tiene como Operador (mismo criterio que el listado de US-15). */
    public InformeGeneralResponse.OperadoresResponse contarOperadores() {
        return jdbc.queryForObject("""
            SELECT COUNT(*)                                                    AS total,
                   COUNT(*) FILTER (WHERE NOT EXISTS (
                       SELECT 1 FROM barrio b WHERE b.operador_id = o.usuario_id)) AS disponibles
            FROM operador o
            """,
            (rs, i) -> new InformeGeneralResponse.OperadoresResponse(rs.getLong("total"), rs.getLong("disponibles")));
    }
}
