package ar.edu.grupo4.accesos.garita;

import ar.edu.grupo4.accesos.garita.dto.BusquedaDniResponse;
import ar.edu.grupo4.accesos.garita.dto.EgresoRequest;
import ar.edu.grupo4.accesos.garita.dto.IngresoRequest;
import ar.edu.grupo4.accesos.garita.dto.MovimientoResponse;
import ar.edu.grupo4.accesos.garita.dto.VerificacionRequest;
import ar.edu.grupo4.accesos.garita.dto.VerificacionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de la Garita (US-37, US-38, US-39, US-40).
 * Todos requieren rol GUARDIA.
 *
 * - GET  /api/garita/buscar?dni=30111222   Buscar trabajador por DNI
 * - GET  /api/garita/foto?dni=...&trabajadorId=...   Foto del vínculo elegido
 * - POST /api/garita/verificar             Verificar acceso antes de ingresar
 * - POST /api/garita/ingreso               Registrar ingreso
 * - POST /api/garita/egreso                Registrar egreso
 *
 * El barrio y el guardia los resuelve GaritaService desde el usuario autenticado (UsuarioActual, T-03), nunca
 * desde el body: el Guardia solo opera sobre su barrio (US-42 CA-3).
 */
@RestController
@RequestMapping("/api/garita")
@PreAuthorize("hasRole('GUARDIA')")
@RequiredArgsConstructor
@Tag(name = "Garita", description = "Búsqueda por DNI, verificación de acceso, ingreso y egreso (Guardia)")
public class GaritaController {

    private final GaritaService garitaService;

    // ──────────────────────────────────────────────────────────────────
    // US-37 – Búsqueda por DNI
    // ──────────────────────────────────────────────────────────────────

    /**
     * GET /api/garita/buscar?dni=30111222
     * Retorna los vínculos laborales del trabajador e indica si hay un ingreso activo en el barrio.
     */
    @GetMapping("/buscar")
    @Operation(summary = "Buscar un trabajador por DNI")
    public BusquedaDniResponse buscar(
            // Mismo límite que el filtro por DNI de los historiales: la pantalla ya lo corta, pero la API también
            @RequestParam
            @NotBlank(message = "El DNI es obligatorio")
            @Size(max = 10, message = "El DNI no puede superar los 10 caracteres")
            @Pattern(regexp = "^\\d+$", message = "El DNI debe contener solo números")
            String dni) {

        return garitaService.buscarPorDni(dni);
    }

    /**
     * GET /api/garita/foto?dni=30111222&trabajadorId=10
     * Devuelve la foto que cargó el vínculo elegido. Pide el DNI además del id para que solo se vea la foto
     * de un trabajador cuyo DNI el Guardia ya buscó; si no coinciden o no hay foto responde 404.
     */
    @GetMapping("/foto")
    @Operation(summary = "Descargar la foto de un vínculo del trabajador buscado")
    public ResponseEntity<Resource> foto(
            @RequestParam
            @NotBlank(message = "El DNI es obligatorio")
            @Size(max = 10, message = "El DNI no puede superar los 10 caracteres")
            @Pattern(regexp = "^\\d+$", message = "El DNI debe contener solo números")
            String dni,
            @RequestParam Long trabajadorId) {

        Resource recurso = garitaService.descargarFoto(dni, trabajadorId);
        // El tipo (JPG o PNG) sale de la extensión del archivo guardado, así el navegador sabe cómo mostrarla
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(recurso).orElse(MediaType.IMAGE_JPEG))
                .body(recurso);
    }

    // ──────────────────────────────────────────────────────────────────
    // US-38 – Verificación de acceso
    // ──────────────────────────────────────────────────────────────────

    /**
     * POST /api/garita/verificar
     * Invoca la función PostgreSQL verificar_acceso y retorna habilitado + motivo.
     */
    @PostMapping("/verificar")
    @Operation(summary = "Verificar si un trabajador puede ingresar")
    public VerificacionResponse verificar(
            @Valid @RequestBody VerificacionRequest request) {

        return garitaService.verificarAcceso(request.trabajadorId());
    }

    // ──────────────────────────────────────────────────────────────────
    // US-39 – Registrar ingreso
    // ──────────────────────────────────────────────────────────────────

    /**
     * POST /api/garita/ingreso
     * Re-verifica y registra el ingreso. Devuelve 422 si la habilitación falló.
     */
    @PostMapping("/ingreso")
    @Operation(summary = "Registrar el ingreso de un trabajador")
    public MovimientoResponse ingreso(
            @Valid @RequestBody IngresoRequest request) {

        return garitaService.registrarIngreso(request.trabajadorId());
    }

    // ──────────────────────────────────────────────────────────────────
    // US-40 – Registrar egreso
    // ──────────────────────────────────────────────────────────────────

    /**
     * POST /api/garita/egreso
     * Busca el ingreso activo del trabajador en el barrio y registra el egreso.
     */
    @PostMapping("/egreso")
    @Operation(summary = "Registrar el egreso de un trabajador")
    public MovimientoResponse egreso(
            @Valid @RequestBody EgresoRequest request) {

        return garitaService.registrarEgreso(request.trabajadorId());
    }
}
