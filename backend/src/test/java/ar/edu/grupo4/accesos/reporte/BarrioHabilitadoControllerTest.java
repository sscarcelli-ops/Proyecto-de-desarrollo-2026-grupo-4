package ar.edu.grupo4.accesos.reporte;

import ar.edu.grupo4.accesos.common.exception.BusinessException;
import ar.edu.grupo4.accesos.common.exception.GlobalExceptionHandler;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.reporte.dto.BarrioHabilitadoResponse;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BarrioHabilitadoControllerTest {

    private MockMvc mockMvc;

    @Mock
    private BarrioHabilitadoService barrioHabilitadoService;

    @Mock
    private UsuarioActual usuarioActual;

    @InjectMocks
    private BarrioHabilitadoController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();
    }

    @Test
    @DisplayName("US-30: GET /api/propio/barrios devuelve 200 con barrios habilitados paginados")
    void listarBarriosHabilitados_devuelveOk() throws Exception {
        when(usuarioActual.perfilIdAprobado()).thenReturn(20L);
        BarrioHabilitadoResponse item = new BarrioHabilitadoResponse(
            1L, "Barrio Los Álamos", "Buenos Aires", "Escobar", "Ruta 8 km 50");
        when(barrioHabilitadoService.listarBarriosHabilitados(eq(20L), any(Pageable.class)))
            .thenReturn(new PageResponse<>(List.of(item), 1, 10, 11, 2));

        mockMvc.perform(get("/api/propio/barrios").param("page", "1").param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.size").value(10))
            .andExpect(jsonPath("$.totalElements").value(11))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.content[0].id").value(1))
            .andExpect(jsonPath("$.content[0].nombre").value("Barrio Los Álamos"))
            .andExpect(jsonPath("$.content[0].provincia").value("Buenos Aires"))
            .andExpect(jsonPath("$.content[0].localidad").value("Escobar"))
            .andExpect(jsonPath("$.content[0].direccion").value("Ruta 8 km 50"));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(barrioHabilitadoService).listarBarriosHabilitados(eq(20L), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(10);
    }

    @Test
    @DisplayName("US-30: GET /api/propio/barrios sin habilitaciones devuelve 200 con lista vacía")
    void listarBarriosHabilitados_sinBarrios_devuelveListaVacia() throws Exception {
        when(usuarioActual.perfilIdAprobado()).thenReturn(20L);
        when(barrioHabilitadoService.listarBarriosHabilitados(eq(20L), any(Pageable.class)))
            .thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/propio/barrios"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isEmpty())
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("US-30: GET /api/propio/barrios con ?sort= devuelve 400 (el orden alfabético es fijo)")
    void listarBarriosHabilitados_conSort_devuelve400() throws Exception {
        when(usuarioActual.perfilIdAprobado()).thenReturn(20L);

        mockMvc.perform(get("/api/propio/barrios").param("sort", "nombre"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ORDEN_INVALIDO"));

        verifyNoInteractions(barrioHabilitadoService);
    }

    @Test
    @DisplayName("US-30: GET /api/propio/barrios con perfil no aprobado devuelve 403 y no consulta barrios")
    void listarBarriosHabilitados_perfilNoAprobado_devuelve403() throws Exception {
        when(usuarioActual.perfilIdAprobado()).thenThrow(new BusinessException("PERFIL_NO_APROBADO",
            "Tu perfil no está aprobado. Contactá al Administrador de la plataforma.", HttpStatus.FORBIDDEN));

        mockMvc.perform(get("/api/propio/barrios"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("PERFIL_NO_APROBADO"));

        verifyNoInteractions(barrioHabilitadoService);
    }
}
