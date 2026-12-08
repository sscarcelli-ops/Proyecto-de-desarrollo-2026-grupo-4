package ar.edu.grupo4.accesos.perfil;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PerfilRepository extends JpaRepository<Perfil, Long> {

    /**
     * US-35: filtro común del listado del Operador y de su conteo, escrito una sola vez para que no se desfasen.
     */
    String FILTRO_APROBADOS_DEL_BARRIO = """
        FROM perfil p
        WHERE p.estado = 'APROBADO'
          AND (CAST(:tipo AS VARCHAR) IS NULL OR p.tipo = CAST(:tipo AS VARCHAR))
          AND (CAST(:condicion AS VARCHAR) IS NULL
               OR (CAST(:condicion AS VARCHAR) = 'HABILITADO') = EXISTS (
                   SELECT 1 FROM habilitacion_barrio hb WHERE hb.perfil_id = p.id AND hb.barrio_id = :barrioId))
        """;

    Optional<Perfil> findByUsuarioId(Long usuarioId);

    /**
     * US-21: trae el perfil bloqueándolo (SELECT ... FOR UPDATE), así dos Administradores no lo suspenden y reactivan
     * a la vez: el segundo espera a que termine el primero y ve el estado ya cambiado.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Perfil p where p.id = :id")
    Optional<Perfil> findByIdForUpdate(@Param("id") Long id);

    boolean existsByUsuarioId(Long usuarioId);

    boolean existsByCuitCuil(String cuitCuil);

    boolean existsByDniTitularAndTipo(String dniTitular, TipoPerfil tipo);

    /** US-09: lo mismo, sin contar la propia solicitud que se corrige (puede reenviar el mismo CUIT o DNI). */
    boolean existsByCuitCuilAndIdNot(String cuitCuil, Long id);

    boolean existsByDniTitularAndTipoAndIdNot(String dniTitular, TipoPerfil tipo, Long id);

    /**
     * US-18: Listado paginado de perfiles (Empresas y Monotributistas) para el Administrador.
     * Carga el usuario asociado para evitar consultas adicionales al mapear email e id de usuario.
     * Orden alfabético por razón social o nombre y apellido; el id desempata nombres iguales para que la paginación
     * no repita ni saltee filas (US-33).
     */
    @EntityGraph(attributePaths = "usuario")
    @Query("""
        SELECT p FROM Perfil p
        WHERE (:estado IS NULL OR p.estado = :estado)
          AND (
            :q IS NULL OR :q = '' OR
            LOWER(p.cuitCuil) LIKE LOWER(CONCAT('%', :q, '%')) ESCAPE '\\' OR
            CAST(FUNCTION('translate', LOWER(p.razonSocial), 'áéíóúüñàèìòù', 'aeiouunaeiou') AS String) LIKE CONCAT('%', :q, '%') ESCAPE '\\' OR
            CAST(FUNCTION('translate', LOWER(p.nombre), 'áéíóúüñàèìòù', 'aeiouunaeiou') AS String) LIKE CONCAT('%', :q, '%') ESCAPE '\\' OR
            CAST(FUNCTION('translate', LOWER(p.apellido), 'áéíóúüñàèìòù', 'aeiouunaeiou') AS String) LIKE CONCAT('%', :q, '%') ESCAPE '\\' OR
            CAST(FUNCTION('translate', LOWER(CONCAT(COALESCE(p.nombre, ''), ' ', COALESCE(p.apellido, ''))), 'áéíóúüñàèìòù', 'aeiouunaeiou') AS String) LIKE CONCAT('%', :q, '%') ESCAPE '\\' OR
            CAST(FUNCTION('translate', LOWER(CONCAT(COALESCE(p.apellido, ''), ' ', COALESCE(p.nombre, ''))), 'áéíóúüñàèìòù', 'aeiouunaeiou') AS String) LIKE CONCAT('%', :q, '%') ESCAPE '\\'
          )
        ORDER BY LOWER(COALESCE(p.razonSocial, p.nombre)) ASC, LOWER(COALESCE(p.apellido, '')) ASC, p.id ASC
    """)
    Page<Perfil> listarConFiltros(
        @Param("estado") EstadoPerfil estado,
        @Param("q") String q,
        Pageable pageable
    );

    /**
     * US-33 y US-35: perfiles Aprobados para el listado del Operador, filtrados por tipo y por su condición en el
     * barrio (null = todos). Mismo orden alfabético que el listado del Administrador, con el id como desempate.
     * Nativa porque la habilitación por barrio es una tabla sin entidad.
     */
    @Query(value = "SELECT p.* " + FILTRO_APROBADOS_DEL_BARRIO + """
        ORDER BY LOWER(COALESCE(p.razon_social, p.nombre)) ASC, LOWER(COALESCE(p.apellido, '')) ASC, p.id ASC
        """,
        countQuery = "SELECT COUNT(*) " + FILTRO_APROBADOS_DEL_BARRIO,
        nativeQuery = true)
    Page<Perfil> listarAprobadosParaBarrio(
        @Param("barrioId") Long barrioId,
        @Param("tipo") String tipo,
        @Param("condicion") String condicion,
        Pageable pageable
    );

    /**
     * US-33: de los perfiles indicados, los que están habilitados en el barrio.
     * Sin fila en habilitacion_barrio el perfil está deshabilitado (RF-05: al aprobarse no tiene ninguna).
     */
    @Query(value = """
        SELECT perfil_id FROM habilitacion_barrio
        WHERE barrio_id = :barrioId AND perfil_id IN (:perfilIds)
        """, nativeQuery = true)
    List<Long> perfilesHabilitadosEnBarrio(
        @Param("barrioId") Long barrioId,
        @Param("perfilIds") Collection<Long> perfilIds
    );

    /** US-34: habilita el perfil en el barrio. Si ya estaba habilitado no cambia nada. */
    @Modifying
    @Query(value = """
        INSERT INTO habilitacion_barrio (perfil_id, barrio_id) VALUES (:perfilId, :barrioId)
        ON CONFLICT (perfil_id, barrio_id) DO NOTHING
        """, nativeQuery = true)
    void habilitarEnBarrio(@Param("perfilId") Long perfilId, @Param("barrioId") Long barrioId);

    /** US-34: deshabilita el perfil en el barrio. Solo borra la fila de ese barrio (RN-02). */
    @Modifying
    @Query(value = "DELETE FROM habilitacion_barrio WHERE perfil_id = :perfilId AND barrio_id = :barrioId",
        nativeQuery = true)
    void deshabilitarEnBarrio(@Param("perfilId") Long perfilId, @Param("barrioId") Long barrioId);

    /** US-30: ids de los barrios en los que el perfil está habilitado. */
    @Query(value = "SELECT barrio_id FROM habilitacion_barrio WHERE perfil_id = :perfilId", nativeQuery = true)
    List<Long> barriosHabilitadosDePerfil(@Param("perfilId") Long perfilId);
}
