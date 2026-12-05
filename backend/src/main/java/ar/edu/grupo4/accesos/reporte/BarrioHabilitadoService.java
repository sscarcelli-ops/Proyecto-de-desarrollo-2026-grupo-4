package ar.edu.grupo4.accesos.reporte;

import ar.edu.grupo4.accesos.barrio.BarrioService;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.perfil.HabilitacionBarrioService;
import ar.edu.grupo4.accesos.reporte.dto.BarrioHabilitadoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * US-30: consulta de los barrios privados activos donde una Empresa o Monotributista
 * está habilitado para operar (RI-03).
 */
@Service
@RequiredArgsConstructor
public class BarrioHabilitadoService {

    private final HabilitacionBarrioService habilitacionBarrioService;
    private final BarrioService barrioService;

    /**
     * Lista paginada y alfabética de barrios activos donde el perfil tiene habilitación vigente.
     */
    @Transactional(readOnly = true)
    public PageResponse<BarrioHabilitadoResponse> listarBarriosHabilitados(Long perfilId, Pageable pageable) {
        List<Long> barrioIds = habilitacionBarrioService.barriosHabilitadosIds(perfilId);
        if (barrioIds.isEmpty()) {
            return PageResponse.from(Page.empty(pageable));
        }
        return PageResponse.from(
            barrioService.listarActivosPorIds(barrioIds, pageable),
            BarrioHabilitadoResponse::from
        );
    }
}
