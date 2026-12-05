package ar.edu.grupo4.accesos.reporte;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * US-22 (RI-04): informe general para el Inicio del Administrador. El detalle de cada barrio y de cada Empresa o
 * Monotributista con su estado está en sus listados paginados (US-45 y US-18), a los que lleva el Inicio.
 */
@RestController
@RequestMapping("/api/reportes/informe-general")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Informes", description = "US-22 (RI-04): informe general del Administrador")
public class InformeGeneralController {

    private final InformeGeneralService informeGeneralService;

    @GetMapping
    @Operation(summary = "Obtener el informe general: barrios, Empresas y Monotributistas y Operadores por estado")
    public InformeGeneralResponse obtener() {
        return informeGeneralService.obtener();
    }
}
