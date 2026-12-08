package ar.edu.grupo4.accesos.garita;

import ar.edu.grupo4.accesos.garita.dto.EgresoRequest;
import ar.edu.grupo4.accesos.garita.dto.IngresoRequest;
import ar.edu.grupo4.accesos.garita.dto.VerificacionRequest;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ByteArrayResource;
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
 * Permisos por rol en GaritaController (@PreAuthorize("hasRole('GUARDIA')") sobre toda la clase): solo el Guardia
 * busca por DNI, ve la foto, verifica y registra ingresos y egresos (US-37 a US-40).
 * Contexto mínimo de Spring con la seguridad de métodos activa y el Service como mock, igual que
 * InformeGeneralControllerPermisosTest.
 */
class GaritaControllerPermisosTest {

    @Configuration
    @EnableMethodSecurity
    static class Contexto {
        @Bean
        GaritaService garitaService() {
            return mock(GaritaService.class);
        }

        @Bean
        GaritaController garitaController(GaritaService garitaService) {
            return new GaritaController(garitaService);
        }
    }

    private AnnotationConfigApplicationContext contexto;
    private GaritaController controller;
    private GaritaService service;

    @BeforeEach
    void setUp() {
        contexto = new AnnotationConfigApplicationContext(Contexto.class);
        controller = contexto.getBean(GaritaController.class);
        service = contexto.getBean(GaritaService.class);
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

    /** Las cinco acciones de la garita, para comprobar que ninguna queda abierta a otro rol. */
    private List<ThrowingCallable> accionesDeLaGarita() {
        return List.of(
            () -> controller.buscar("30111222"),
            () -> controller.foto("30111222", 10L),
            () -> controller.verificar(new VerificacionRequest(10L)),
            () -> controller.ingreso(new IngresoRequest(10L)),
            () -> controller.egreso(new EgresoRequest(10L)));
    }

    @Test
    @DisplayName("US-37: el Guardia busca por DNI y ve la foto del vínculo")
    void guardiaBuscaYVeLaFoto() {
        sesionCon("GUARDIA");
        when(service.descargarFoto("30111222", 10L)).thenReturn(new ByteArrayResource(new byte[] {1}));

        controller.buscar("30111222");
        assertThat(controller.foto("30111222", 10L).getStatusCode()).isEqualTo(HttpStatus.OK);

        verify(service).buscarPorDni("30111222");
        verify(service).descargarFoto("30111222", 10L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OPERADOR", "EMPRESA", "MONOTRIBUTISTA", "USUARIO"})
    @DisplayName("US-37 a US-40: un usuario que no es Guardia no puede usar ninguna acción de la garita")
    void otrosRolesNoPueden(String rol) {
        sesionCon(rol);

        for (ThrowingCallable accion : accionesDeLaGarita()) {
            assertThatThrownBy(accion).isInstanceOf(AccessDeniedException.class);
        }
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("US-37 a US-40: sin autenticación se lanza error de autenticación")
    void sinTokenDaErrorAutenticacion() {
        for (ThrowingCallable accion : accionesDeLaGarita()) {
            assertThatThrownBy(accion).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        }
        verifyNoInteractions(service);
    }
}
