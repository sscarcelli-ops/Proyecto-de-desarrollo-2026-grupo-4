package ar.edu.grupo4.accesos.reporte;

import ar.edu.grupo4.accesos.common.exception.BusinessException;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.reporte.dto.BarrioHabilitadoResponse;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * US-30: permisos de BarrioHabilitadoController (@PreAuthorize("hasAnyRole('EMPRESA', 'MONOTRIBUTISTA')")).
 * Contexto mínimo de Spring con seguridad de métodos activa y sin base de datos, igual que
 * MovimientoPropioControllerPermisosTest.
 */
class BarrioHabilitadoControllerPermisosTest {

    @Configuration
    @EnableMethodSecurity
    static class Contexto {
        @Bean
        BarrioHabilitadoService barrioHabilitadoService() {
            return mock(BarrioHabilitadoService.class);
        }

        @Bean
        UsuarioActual usuarioActual() {
            return mock(UsuarioActual.class);
        }

        @Bean
        BarrioHabilitadoController barrioHabilitadoController(BarrioHabilitadoService barrioHabilitadoService,
                                                              UsuarioActual usuarioActual) {
            return new BarrioHabilitadoController(barrioHabilitadoService, usuarioActual);
        }
    }

    private AnnotationConfigApplicationContext contexto;
    private BarrioHabilitadoController controller;
    private BarrioHabilitadoService service;
    private UsuarioActual usuarioActual;

    @BeforeEach
    void setUp() {
        contexto = new AnnotationConfigApplicationContext(Contexto.class);
        controller = contexto.getBean(BarrioHabilitadoController.class);
        service = contexto.getBean(BarrioHabilitadoService.class);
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
    @DisplayName("US-30: Empresa y Monotributista aprobados consultan sus barrios usando el perfil de la sesión")
    void perfilAprobadoListaSusBarrios(String rol) {
        sesionCon(rol);
        when(usuarioActual.perfilIdAprobado()).thenReturn(7L);
        Pageable pageable = PageRequest.of(0, 10);
        PageResponse<BarrioHabilitadoResponse> respuesta = new PageResponse<>(List.of(), 0, 10, 0, 0);
        when(service.listarBarriosHabilitados(7L, pageable)).thenReturn(respuesta);

        assertThat(controller.listarBarriosHabilitados(pageable)).isEqualTo(respuesta);
        verify(service).listarBarriosHabilitados(7L, pageable);
    }

    @Test
    @DisplayName("US-30/43: un perfil pendiente, rechazado o suspendido recibe 403 y no llega al Service")
    void perfilNoAprobadoRecibe403() {
        sesionCon("EMPRESA");
        when(usuarioActual.perfilIdAprobado()).thenThrow(new BusinessException("PERFIL_NO_APROBADO",
            "Tu perfil no está aprobado. Contactá al Administrador de la plataforma.", HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> controller.listarBarriosHabilitados(PageRequest.of(0, 10)))
            .isInstanceOf(BusinessException.class)
            .hasFieldOrPropertyWithValue("code", "PERFIL_NO_APROBADO")
            .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("US-30: sin autenticación lanza error de autenticación sin tocar el Service ni UsuarioActual")
    void sinTokenDaErrorAutenticacion() {
        assertThatThrownBy(() -> controller.listarBarriosHabilitados(PageRequest.of(0, 10)))
            .isInstanceOf(AuthenticationCredentialsNotFoundException.class);

        verifyNoInteractions(service, usuarioActual);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"ADMIN", "OPERADOR", "GUARDIA"})
    @DisplayName("US-30: otro rol recibe AccessDeniedException y no llega al Service ni a UsuarioActual")
    void otroRolRecibe403(String rol) {
        sesionCon(rol);

        assertThatThrownBy(() -> controller.listarBarriosHabilitados(PageRequest.of(0, 10)))
            .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(service, usuarioActual);
    }

    @Test
    @DisplayName("US-30: ?sort= es rechazado con ORDEN_INVALIDO antes de llamar al Service")
    void sortSeRechaza() {
        sesionCon("MONOTRIBUTISTA");
        when(usuarioActual.perfilIdAprobado()).thenReturn(7L);
        Pageable conSort = PageRequest.of(0, 10, Sort.by("nombre"));

        assertThatThrownBy(() -> controller.listarBarriosHabilitados(conSort))
            .isInstanceOf(BusinessException.class)
            .hasFieldOrPropertyWithValue("code", "ORDEN_INVALIDO");

        verifyNoInteractions(service);
    }
}
