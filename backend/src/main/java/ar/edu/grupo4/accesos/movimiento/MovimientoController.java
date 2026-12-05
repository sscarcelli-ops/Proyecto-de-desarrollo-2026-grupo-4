package ar.edu.grupo4.accesos.movimiento;

import ar.edu.grupo4.accesos.common.paging.OrdenPermitido;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.movimiento.dto.EntidadFiltroResponse;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoFiltros;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoHistorialResponse;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import java.util.Set;

/**
 * US-36: Consultar el historial de accesos del barrio (Operador).
 */
@RestController
@RequestMapping("/api/barrio/movimientos")
@PreAuthorize("hasRole('OPERADOR')")
@RequiredArgsConstructor
@Tag(name = "Historial del barrio", description = "US-36: historial de accesos del barrio (Operador)")
public class MovimientoController {

    private final MovimientoService movimientoService;
    private final UsuarioActual usuarioActual;

    @GetMapping
    @Operation(summary = "Consultar el historial de accesos del barrio, paginado y con filtros")
    public PageResponse<MovimientoHistorialResponse> consultarHistorial(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false)
            @Size(max = 10, message = "El DNI no puede superar los 10 caracteres")
            @Pattern(regexp = "^\\d+$", message = "El DNI debe contener solo números")
            String dni,
            @RequestParam(required = false) Long perfilId,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        Long barrioId = usuarioActual.barrioId();
        MovimientoFiltros filtros = new MovimientoFiltros(desde, hasta, dni, perfilId);
        return movimientoService.consultarHistorial(barrioId, filtros, OrdenPermitido.validar(pageable, Set.of()));
    }

    @GetMapping("/entidades")
    @Operation(summary = "Buscar las Empresas y Monotributistas para el filtro del historial (paginado)")
    public PageResponse<EntidadFiltroResponse> listarEntidadesFiltro(
            @RequestParam(required = false)
            @Size(max = 100, message = "La búsqueda no puede superar los 100 caracteres")
            String q,
            @RequestParam(required = false) Long id,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        Long barrioId = usuarioActual.barrioId();
        return movimientoService.listarEntidadesFiltro(barrioId, q, id, OrdenPermitido.validar(pageable, Set.of()));
    }
}
