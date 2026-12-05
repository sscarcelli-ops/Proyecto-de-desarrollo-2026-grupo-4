package ar.edu.grupo4.accesos.reporte;

import ar.edu.grupo4.accesos.common.paging.OrdenPermitido;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.reporte.dto.BarrioHabilitadoResponse;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * US-30: barrios privados en los que la Empresa o el Monotributista autenticado está habilitado para operar
 * (RI-03, RN-14). El perfil sale siempre de {@link UsuarioActual} y debe estar aprobado (403 si está
 * pendiente, rechazado o suspendido).
 */
@RestController
@RequestMapping("/api/propio/barrios")
@PreAuthorize("hasAnyRole('EMPRESA', 'MONOTRIBUTISTA')")
@RequiredArgsConstructor
public class BarrioHabilitadoController {

    private final BarrioHabilitadoService barrioHabilitadoService;
    private final UsuarioActual usuarioActual;

    @GetMapping
    public PageResponse<BarrioHabilitadoResponse> listarBarriosHabilitados(
            @PageableDefault(size = 10) Pageable pageable
    ) {
        Long perfilId = usuarioActual.perfilIdAprobado();
        return barrioHabilitadoService.listarBarriosHabilitados(
            perfilId,
            OrdenPermitido.validar(pageable, Set.of())
        );
    }
}
