package ar.edu.grupo4.accesos.perfil;

import ar.edu.grupo4.accesos.common.paging.OrdenPermitido;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.perfil.dto.PerfilResponse;
import ar.edu.grupo4.accesos.perfil.dto.RechazarPerfilRequest;
import ar.edu.grupo4.accesos.perfil.dto.SolicitarPerfilRequest;
import ar.edu.grupo4.accesos.perfil.dto.SuspenderPerfilRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Empresas y Monotributistas", description = "Solicitud de perfil (registro paso 3) y su revisión por el Administrador")
public class PerfilController {

    private final PerfilService perfilService;

    /**
     * US-03: paso 3 del registro. Declarar perfil fiscal de Empresa o Monotributista.
     * Requiere sesión activa (el JWT que entrega la creación de la cuenta, US-02).
     */
    @PostMapping(value = "/perfil", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enviar la solicitud de perfil de Empresa o Monotributista (registro paso 3)")
    public PerfilResponse solicitar(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute SolicitarPerfilRequest request
    ) {
        Long usuarioId = Long.valueOf(jwt.getSubject());
        return perfilService.solicitar(usuarioId, request);
    }

    /**
     * US-09: corrige y reenvía la solicitud rechazada de la cuenta en sesión. Mismos datos que US-03; la constancia
     * es opcional (sin archivo, queda la anterior). La solicitud se busca por el usuario del token, nunca por un id.
     */
    @PutMapping(value = "/perfil", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Corregir y reenviar la solicitud rechazada")
    public PerfilResponse reenviar(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute SolicitarPerfilRequest request
    ) {
        Long usuarioId = Long.valueOf(jwt.getSubject());
        return perfilService.reenviar(usuarioId, request);
    }

    /**
     * US-08: Consulta el perfil asociado a la cuenta en sesión (para saber si tiene solicitud y en qué estado).
     */
    @GetMapping("/perfil/mi-solicitud")
    @Operation(summary = "Consultar la solicitud de la cuenta en sesión")
    public PerfilResponse miSolicitud(@AuthenticationPrincipal Jwt jwt) {
        Long usuarioId = Long.valueOf(jwt.getSubject());
        return perfilService.obtenerPorUsuarioId(usuarioId);
    }

    /**
     * US-18: Listado paginado de Empresas y Monotributistas con filtros opcionales de estado y búsqueda.
     * Solo accesible por el Administrador de la plataforma.
     */
    @GetMapping("/perfiles")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar Empresas y Monotributistas, paginado y con filtros")
    public PageResponse<PerfilResponse> listar(
        @RequestParam(required = false) EstadoPerfil estado,
        @RequestParam(required = false) @Size(max = 100, message = "La búsqueda no puede superar los 100 caracteres") String q,
        @PageableDefault(size = 10) Pageable pageable
    ) {
        // El orden lo fija la consulta (alfabético, RNF-08): no se acepta ?sort=
        return perfilService.listar(estado, q, OrdenPermitido.validar(pageable, Set.of()));
    }

    /**
     * US-18: Detalle de un perfil específico para el Administrador.
     */
    @GetMapping("/perfiles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Obtener una Empresa o Monotributista")
    public PerfilResponse obtenerPorId(@PathVariable Long id) {
        return perfilService.obtenerPorId(id);
    }

    /**
     * US-18: Descarga o visualización de la constancia de inscripción en PDF.
     * Solo accesible por el Administrador.
     */
    @GetMapping("/perfiles/{id}/constancia")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ver la constancia de inscripción (PDF)")
    public ResponseEntity<Resource> obtenerConstancia(@PathVariable Long id) {
        Resource resource = perfilService.obtenerConstancia(id);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"constancia-" + id + ".pdf\"")
            .body(resource);
    }

    /**
     * US-20: Aprueba la solicitud de una Empresa o Monotributista.
     * Asigna el rol correspondiente y deja el perfil deshabilitado en todos los barrios.
     */
    @PostMapping("/perfiles/{id}/aprobar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Aprobar una solicitud")
    public PerfilResponse aprobar(@PathVariable Long id) {
        return perfilService.aprobar(id);
    }

    /**
     * US-20: Rechaza la solicitud de una Empresa o Monotributista con motivo obligatorio.
     */
    @PostMapping("/perfiles/{id}/rechazar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Rechazar una solicitud con motivo")
    public PerfilResponse rechazar(
        @PathVariable Long id,
        @Valid @RequestBody RechazarPerfilRequest request
    ) {
        return perfilService.rechazar(id, request);
    }

    /**
     * US-21: suspende una Empresa o Monotributista aprobado. El motivo es opcional: el cuerpo puede no venir.
     */
    @PostMapping("/perfiles/{id}/suspender")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Suspender una Empresa o Monotributista")
    public PerfilResponse suspender(
        @PathVariable Long id,
        @Valid @RequestBody(required = false) SuspenderPerfilRequest request
    ) {
        return perfilService.suspender(id, request);
    }

    /**
     * US-21: reactiva una Empresa o Monotributista suspendido, con sus habilitaciones por barrio.
     */
    @PostMapping("/perfiles/{id}/reactivar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reactivar una Empresa o Monotributista suspendido")
    public PerfilResponse reactivar(@PathVariable Long id) {
        return perfilService.reactivar(id);
    }
}
