package ar.edu.grupo4.accesos.movimiento;

import ar.edu.grupo4.accesos.common.exception.BusinessException;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.movimiento.dto.BarrioFiltroResponse;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioFiltros;
import ar.edu.grupo4.accesos.movimiento.dto.MovimientoPropioResponse;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * US-31 y US-46: permisos de MovimientoPropioController (@PreAuthorize("hasAnyRole('EMPRESA', 'MONOTRIBUTISTA')")).
 * Contexto mínimo de Spring con la seguridad de métodos activa y sin base de datos, igual que
 * MovimientoControllerPermisosTest (US-36).
 */
class MovimientoPropioControllerPermisosTest {

    @Configuration
    @EnableMethodSecurity
    static class Contexto {
        @Bean
        MovimientoService movimientoService() {
            return mock(MovimientoService.class);
        }

        @Bean
        UsuarioActual usuarioActual() {
            return mock(UsuarioActual.class);
        }

        @Bean
        MovimientoPropioController movimientoPropioController(MovimientoService movimientoService,
                                                              UsuarioActual usuarioActual) {
            return new MovimientoPropioController(movimientoService, usuarioActual);
        }
    }

    private AnnotationConfigApplicationContext contexto;
    private MovimientoPropioController controller;
    private MovimientoService service;
    private UsuarioActual usuarioActual;

    @BeforeEach
    void setUp() {
        contexto = new AnnotationConfigApplicationContext(Contexto.class);
        controller = contexto.getBean(MovimientoPropioController.class);
        service = contexto.getBean(MovimientoService.class);
        usuarioActual = contexto.getBean(UsuarioActual.class);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        contexto.close();
    }

    private static void sesionCon(String rol) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
            "1", null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"EMPRESA", "MONOTRIBUTISTA"})
    @DisplayName("US-31/46: Empresa y Monotributista consultan su historial, siempre con el perfil de la sesión")
    void perfilAprobadoConsultaSuHistorial(String rol) {
        sesionCon(rol);
        when(usuarioActual.perfilIdAprobado()).thenReturn(5L);
        Pageable pageable = PageRequest.of(0, 10);
        PageResponse<MovimientoPropioResponse> respuesta = new PageResponse<>(List.of(), 0, 10, 0, 0);
        when(service.consultarHistorialPropio(eq(5L), any(MovimientoPropioFiltros.class), eq(pageable)))
            .thenReturn(respuesta);

        LocalDate desde = LocalDate.of(2026, 11, 1);
        assertThat(controller.consultarHistorialPropio(desde, null, "30111222", 2L, pageable)).isEqualTo(respuesta);

        ArgumentCaptor<MovimientoPropioFiltros> filtros = ArgumentCaptor.forClass(MovimientoPropioFiltros.class);
        verify(service).consultarHistorialPropio(eq(5L), filtros.capture(), eq(pageable));
        assertThat(filtros.getValue()).isEqualTo(new MovimientoPropioFiltros(desde, null, "30111222", 2L));
    }

    @Test
    @DisplayName("US-31: la Empresa lista los barrios donde está habilitada")
    void empresaListaSusBarrios() {
        sesionCon("EMPRESA");
        when(usuarioActual.perfilIdAprobado()).thenReturn(5L);
        List<BarrioFiltroResponse> barrios = List.of(new BarrioFiltroResponse(1L, "Barrio Los Álamos"));
        when(service.listarBarriosHabilitados(5L)).thenReturn(barrios);

        assertThat(controller.listarBarriosHabilitados()).isEqualTo(barrios);
    }

    @Test
    @DisplayName("US-46 CA-3: un perfil pendiente, rechazado o suspendido recibe 403 y no llega al Service")
    void perfilNoAprobadoRecibe403() {
        sesionCon("MONOTRIBUTISTA");
        when(usuarioActual.perfilIdAprobado()).thenThrow(new BusinessException("PERFIL_NO_APROBADO",
            "Tu perfil no está aprobado. Contactá al Administrador de la plataforma.", HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> controller.consultarHistorialPropio(null, null, null, null, PageRequest.of(0, 10)))
            .isInstanceOf(BusinessException.class)
            .hasFieldOrPropertyWithValue("code", "PERFIL_NO_APROBADO")
            .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("US-31/46: sin autenticación se lanza error de autenticación")
    void sinTokenDaErrorAutenticacion() {
        assertThatThrownBy(() -> controller.consultarHistorialPropio(null, null, null, null, PageRequest.of(0, 10)))
            .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        assertThatThrownBy(() -> controller.listarBarriosHabilitados())
            .isInstanceOf(AuthenticationCredentialsNotFoundException.class);

        verifyNoInteractions(service);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"ADMIN", "OPERADOR", "GUARDIA"})
    @DisplayName("US-31/46: otro rol recibe 403 y no llega al Service ni a UsuarioActual")
    void otroRolRecibe403(String rol) {
        sesionCon(rol);

        assertThatThrownBy(() -> controller.consultarHistorialPropio(null, null, null, null, PageRequest.of(0, 10)))
            .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> controller.listarBarriosHabilitados())
            .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(service);
        verifyNoInteractions(usuarioActual);
    }

    @Test
    @DisplayName("US-31/46: no se puede ordenar el historial por ?sort= (se rechaza con ORDEN_INVALIDO)")
    void sortSeRechaza() {
        sesionCon("EMPRESA");
        when(usuarioActual.perfilIdAprobado()).thenReturn(5L);

        Pageable conSort = PageRequest.of(0, 10, Sort.by("trabajadorDni"));

        assertThatThrownBy(() -> controller.consultarHistorialPropio(null, null, null, null, conSort))
            .isInstanceOf(BusinessException.class)
            .hasFieldOrPropertyWithValue("code", "ORDEN_INVALIDO");

        verifyNoInteractions(service);
    }
}
