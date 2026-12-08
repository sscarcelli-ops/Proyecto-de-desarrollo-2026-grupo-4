package ar.edu.grupo4.accesos.movimiento;

import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.movimiento.dto.BarrioFiltroResponse;
import ar.edu.grupo4.accesos.movimiento.dto.EntidadFiltroResponse;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoFiltros;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoHistorialResponse;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioFiltros;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class MovimientoService {

    private final MovimientoRepository movimientoRepository;

    /**
     * Cierra con un egreso automático los ingresos abiertos de un barrio (US-12: al desactivarlo). Se exige una
     * transacción en curso (MANDATORY): los egresos se registran junto con el cambio de estado, o ninguno de los dos.
     *
     * @return cuántos egresos se registraron
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int registrarEgresosAutomaticos(Long barrioId, String motivo) {
        return movimientoRepository.registrarEgresosAutomaticos(barrioId, motivo);
    }

    /**
     * US-21: cierra con un egreso automático los ingresos abiertos de los trabajadores de un perfil, en todos los
     * barrios (al suspender la Empresa o el Monotributista). Igual que al desactivar un barrio, exige una transacción
     * en curso: los egresos se registran junto con la suspensión, o ninguno de los dos.
     *
     * @return cuántos egresos se registraron
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int registrarEgresosAutomaticosDePerfil(Long perfilId, String motivo) {
        return movimientoRepository.registrarEgresosAutomaticosDePerfil(perfilId, motivo);
    }

    /**
     * US-36: Consulta paginada del historial de accesos del barrio.
     */
    @Transactional(readOnly = true)
    public PageResponse<MovimientoHistorialResponse> consultarHistorial(Long barrioId, MovimientoFiltros filtros, Pageable pageable) {
        return movimientoRepository.consultarHistorial(barrioId, filtros, pageable);
    }

    /**
     * US-36: Empresas y Monotributistas con al menos un movimiento en el barrio, para el filtro. Incluye a los que
     * hoy están deshabilitados o suspendidos: su historial se sigue pudiendo consultar. Paginado y con búsqueda por
     * razón social, nombre, apellido o CUIT/CUIL, sin distinguir mayúsculas ni tildes: así el desplegable anda igual
     * con 10 o con miles de entidades.
     */
    @Transactional(readOnly = true)
    public PageResponse<EntidadFiltroResponse> listarEntidadesFiltro(Long barrioId, String q, Long id, Pageable pageable) {
        String texto = (q != null && !q.isBlank()) ? escaparLike(sinTildes(q.trim())) : null;
        return movimientoRepository.listarEntidadesDelBarrio(barrioId, texto, id, pageable);
    }

    // Minúsculas y sin tildes, igual que el TRANSLATE de la consulta: "Álvarez" -> "alvarez", "Núñez" -> "nunez"
    private String sinTildes(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    // Lo que escribe la persona se busca como texto: %, _ y la barra no actúan como comodines
    private String escaparLike(String texto) {
        return texto
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
    }

    /**
     * US-31 y US-46: historial propio de una Empresa o Monotributista (RI-02, RN-14). El perfil lo pasa el Controller
     * desde UsuarioActual, así que solo se ven los movimientos de sus propios trabajadores.
     */
    @Transactional(readOnly = true)
    public PageResponse<MovimientoPropioResponse> consultarHistorialPropio(Long perfilId, MovimientoPropioFiltros filtros,
                                                                           Pageable pageable) {
        return movimientoRepository.consultarHistorialPropio(perfilId, filtros, pageable);
    }

    /** US-31: barrios donde el perfil está habilitado, para el filtro de barrio. */
    @Transactional(readOnly = true)
    public List<BarrioFiltroResponse> listarBarriosHabilitados(Long perfilId) {
        return movimientoRepository.listarBarriosHabilitados(perfilId);
    }
}
