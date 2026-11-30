package ar.edu.grupo4.accesos.movimiento;

import ar.edu.grupo4.accesos.common.paging.OrdenPermitido;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.movimiento.dto.BarrioFiltroResponse;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioFiltros;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioResponse;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * US-31 (Empresa) y US-46 (Monotributista): historial de accesos propio. Solo los movimientos de los trabajadores del
 * perfil que inició sesión (RI-02, RN-14): el perfil sale de UsuarioActual, nunca del pedido, y tiene que estar
 * aprobado (un perfil pendiente, rechazado o suspendido recibe 403).
 */
@RestController
@RequestMapping("/api/propio/movimientos")
@PreAuthorize("hasAnyRole('EMPRESA', 'MONOTRIBUTISTA')")
@RequiredArgsConstructor
public class MovimientoPropioController {

    private final MovimientoService movimientoService;
    private final UsuarioActual usuarioActual;

    @GetMapping
    public PageResponse<MovimientoPropioResponse> consultarHistorialPropio(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false)
            @Size(max = 10, message = "El DNI no puede superar los 10 caracteres")
            @Pattern(regexp = "^\\d+$", message = "El DNI debe contener solo números")
            String dni,
            @RequestParam(required = false) Long barrioId,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        Long perfilId = usuarioActual.perfilIdAprobado();
        MovimientoPropioFiltros filtros = new MovimientoPropioFiltros(desde, hasta, dni, barrioId);
        return movimientoService.consultarHistorialPropio(perfilId, filtros, OrdenPermitido.validar(pageable, Set.of()));
    }

    /** US-31: barrios donde el perfil está habilitado, para el filtro de barrio. */
    @GetMapping("/barrios")
    public List<BarrioFiltroResponse> listarBarriosHabilitados() {
        return movimientoService.listarBarriosHabilitados(usuarioActual.perfilIdAprobado());
    }
}
