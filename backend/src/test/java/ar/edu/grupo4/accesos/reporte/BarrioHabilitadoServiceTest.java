package ar.edu.grupo4.accesos.reporte;

import ar.edu.grupo4.accesos.barrio.Barrio;
import ar.edu.grupo4.accesos.barrio.BarrioService;
import ar.edu.grupo4.accesos.barrio.EstadoBarrio;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.perfil.HabilitacionBarrioService;
import ar.edu.grupo4.accesos.reporte.dto.BarrioHabilitadoResponse;
import ar.edu.grupo4.accesos.ubicacion.Localidad;
import ar.edu.grupo4.accesos.ubicacion.Provincia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** US-30: listado de barrios privados activos en los que un perfil está habilitado. */
class BarrioHabilitadoServiceTest {

    private static final Long PERFIL_ID = 15L;
    private static final Provincia BUENOS_AIRES = new Provincia("06", "Buenos Aires");
    private static final Localidad ESCOBAR = new Localidad("06252010", "Escobar", "Escobar", BUENOS_AIRES);

    private final HabilitacionBarrioService habilitacionBarrioService = mock(HabilitacionBarrioService.class);
    private final BarrioService barrioService = mock(BarrioService.class);
    private BarrioHabilitadoService service;

    @BeforeEach
    void setUp() {
        service = new BarrioHabilitadoService(habilitacionBarrioService, barrioService);
    }

    @Test
    @DisplayName("US-30: sin habilitaciones devuelve página vacía sin consultar al módulo barrio")
    void listarBarriosHabilitados_sinHabilitaciones_devuelvePaginaVacia() {
        Pageable pageable = PageRequest.of(0, 10);
        when(habilitacionBarrioService.barriosHabilitadosIds(PERFIL_ID)).thenReturn(List.of());

        PageResponse<BarrioHabilitadoResponse> resultado = service.listarBarriosHabilitados(PERFIL_ID, pageable);

        assertThat(resultado.content()).isEmpty();
        assertThat(resultado.page()).isZero();
        assertThat(resultado.size()).isEqualTo(10);
        assertThat(resultado.totalElements()).isZero();
        assertThat(resultado.totalPages()).isZero();
        verifyNoInteractions(barrioService);
    }

    @Test
    @DisplayName("US-30: devuelve los barrios activos mapeados con provincia, localidad y dirección")
    void listarBarriosHabilitados_conHabilitaciones_mapeaUbicacionYPagina() {
        Pageable pageable = PageRequest.of(0, 10);
        Barrio alamos = new Barrio("Barrio Los Álamos", ESCOBAR, "Ruta 8 km 50");
        alamos.setId(1L);
        alamos.setEstado(EstadoBarrio.ACTIVO);

        List<Long> ids = List.of(1L, 2L);
        Page<Barrio> pagina = new PageImpl<>(List.of(alamos), pageable, 1);
        when(habilitacionBarrioService.barriosHabilitadosIds(PERFIL_ID)).thenReturn(ids);
        when(barrioService.listarActivosPorIds(ids, pageable)).thenReturn(pagina);

        PageResponse<BarrioHabilitadoResponse> resultado = service.listarBarriosHabilitados(PERFIL_ID, pageable);

        assertThat(resultado.totalElements()).isEqualTo(1);
        assertThat(resultado.content()).containsExactly(
            new BarrioHabilitadoResponse(1L, "Barrio Los Álamos", "Buenos Aires", "Escobar", "Ruta 8 km 50")
        );
        verify(barrioService).listarActivosPorIds(ids, pageable);
    }

    @Test
    @DisplayName("US-30: un barrio anterior sin localidad devuelve provincia y localidad en null")
    void listarBarriosHabilitados_sinLocalidad_devuelveCamposUbicacionNull() {
        Pageable pageable = PageRequest.of(0, 10);
        Barrio viejo = new Barrio("Barrio Sin Ubicación", null, "Calle 123");
        viejo.setId(9L);
        viejo.setEstado(EstadoBarrio.ACTIVO);

        when(habilitacionBarrioService.barriosHabilitadosIds(PERFIL_ID)).thenReturn(List.of(9L));
        when(barrioService.listarActivosPorIds(List.of(9L), pageable))
            .thenReturn(new PageImpl<>(List.of(viejo), pageable, 1));

        PageResponse<BarrioHabilitadoResponse> resultado = service.listarBarriosHabilitados(PERFIL_ID, pageable);

        assertThat(resultado.content()).containsExactly(
            new BarrioHabilitadoResponse(9L, "Barrio Sin Ubicación", null, null, "Calle 123")
        );
    }
}
