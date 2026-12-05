package ar.edu.grupo4.accesos.movimiento;

import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.movimiento.dto.BarrioFiltroResponse;
import ar.edu.grupo4.accesos.movimiento.dto.EntidadFiltroResponse;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoFiltros;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoHistorialResponse;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioFiltros;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MovimientoServiceTest {

    private final MovimientoRepository repository = mock(MovimientoRepository.class);
    private final MovimientoService service = new MovimientoService(repository);

    @Test
    void registrarEgresosAutomaticosDevuelveCuantosRegistroElRepositorio() {
        when(repository.registrarEgresosAutomaticos(8L, "Motivo")).thenReturn(3);

        assertThat(service.registrarEgresosAutomaticos(8L, "Motivo")).isEqualTo(3);
        verify(repository).registrarEgresosAutomaticos(8L, "Motivo");
    }

    @Test
    @DisplayName("US-36: Delega la consulta paginada del historial en el repositorio")
    void consultarHistorial_delegaEnRepositorio() {
        Long barrioId = 1L;
        MovimientoFiltros filtros = new MovimientoFiltros(LocalDate.now(), LocalDate.now(), "30111222", 10L);
        Pageable pageable = PageRequest.of(0, 10);

        MovimientoHistorialResponse item = new MovimientoHistorialResponse(
                1L, OffsetDateTime.now(), "INGRESO", "Juan", "Pérez", "30111222",
                "EMPRESA", "Limpiezas S.A.", null
        );
        PageResponse<MovimientoHistorialResponse> mockPage = new PageResponse<>(List.of(item), 0, 10, 1, 1);

        when(repository.consultarHistorial(barrioId, filtros, pageable)).thenReturn(mockPage);

        PageResponse<MovimientoHistorialResponse> result = service.consultarHistorial(barrioId, filtros, pageable);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).tipo()).isEqualTo("INGRESO");
        verify(repository).consultarHistorial(barrioId, filtros, pageable);
    }

    @Test
    @DisplayName("US-36: Delega el listado de entidades para el filtro en el repositorio")
    void listarEntidadesFiltro_delegaEnRepositorio() {
        Long barrioId = 1L;
        Pageable pageable = PageRequest.of(0, 20);
        EntidadFiltroResponse entidad = new EntidadFiltroResponse(10L, "Limpiezas S.A.", "EMPRESA");
        PageResponse<EntidadFiltroResponse> pagina = new PageResponse<>(List.of(entidad), 0, 20, 1, 1);
        when(repository.listarEntidadesDelBarrio(barrioId, null, null, pageable)).thenReturn(pagina);

        PageResponse<EntidadFiltroResponse> result = service.listarEntidadesFiltro(barrioId, null, null, pageable);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).nombre()).isEqualTo("Limpiezas S.A.");
        verify(repository).listarEntidadesDelBarrio(barrioId, null, null, pageable);
    }

    @Test
    @DisplayName("US-36: La búsqueda de entidades llega en minúsculas, sin tildes y con los comodines escapados")
    void listarEntidadesFiltro_normalizaElTexto() {
        Pageable pageable = PageRequest.of(0, 20);
        PageResponse<EntidadFiltroResponse> vacia = new PageResponse<>(List.of(), 0, 20, 0, 0);
        when(repository.listarEntidadesDelBarrio(1L, "alvarez 50\\%", null, pageable)).thenReturn(vacia);

        service.listarEntidadesFiltro(1L, "  Álvarez 50%  ", null, pageable);

        verify(repository).listarEntidadesDelBarrio(1L, "alvarez 50\\%", null, pageable);
    }

    @Test
    @DisplayName("US-31/46: Delega el historial propio en el repositorio con el perfil y los filtros")
    void consultarHistorialPropio_delegaEnRepositorio() {
        Long perfilId = 5L;
        MovimientoPropioFiltros filtros = new MovimientoPropioFiltros(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15), "30111222", 1L);
        Pageable pageable = PageRequest.of(0, 10);

        MovimientoPropioResponse mov = new MovimientoPropioResponse(
                100L, OffsetDateTime.now(), "INGRESO", "Juan", "Pérez", "30111222", "Los Álamos", null);
        PageResponse<MovimientoPropioResponse> pagina = new PageResponse<>(List.of(mov), 0, 10, 1, 1);
        when(repository.consultarHistorialPropio(perfilId, filtros, pageable)).thenReturn(pagina);

        PageResponse<MovimientoPropioResponse> result = service.consultarHistorialPropio(perfilId, filtros, pageable);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).barrioNombre()).isEqualTo("Los Álamos");
        verify(repository).consultarHistorialPropio(perfilId, filtros, pageable);
    }

    @Test
    @DisplayName("US-31: Delega los barrios habilitados del perfil en el repositorio")
    void listarBarriosHabilitados_delegaEnRepositorio() {
        List<BarrioFiltroResponse> barrios = List.of(
                new BarrioFiltroResponse(1L, "Los Álamos"), new BarrioFiltroResponse(2L, "Los Robles"));
        when(repository.listarBarriosHabilitados(5L)).thenReturn(barrios);

        List<BarrioFiltroResponse> result = service.listarBarriosHabilitados(5L);

        assertThat(result).extracting(BarrioFiltroResponse::nombre).containsExactly("Los Álamos", "Los Robles");
        verify(repository).listarBarriosHabilitados(5L);
    }
}
