package ar.edu.grupo4.accesos.reporte;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * US-22 CA-3: solo el Administrador ve el informe general (@PreAuthorize("hasRole('ADMIN')")).
 * Contexto mínimo de Spring con la seguridad de métodos activa y el Service como mock, igual que
 * MovimientoControllerPermisosTest (US-36).
 */
class InformeGeneralControllerPermisosTest {

    @Configuration
    @EnableMethodSecurity
    static class Contexto {
        @Bean
        InformeGeneralService informeGeneralService() {
            return mock(InformeGeneralService.class);
        }

        @Bean
        InformeGeneralController informeGeneralController(InformeGeneralService informeGeneralService) {
            return new InformeGeneralController(informeGeneralService);
        }
    }

    private AnnotationConfigApplicationContext contexto;
    private InformeGeneralController controller;
    private InformeGeneralService service;

    @BeforeEach
    void setUp() {
        contexto = new AnnotationConfigApplicationContext(Contexto.class);
        controller = contexto.getBean(InformeGeneralController.class);
        service = contexto.getBean(InformeGeneralService.class);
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

    @Test
    @DisplayName("US-22: el Administrador obtiene el informe general")
    void administradorObtieneElInforme() {
        sesionCon("ADMIN");
        InformeGeneralResponse informe = new InformeGeneralResponse(
            new InformeGeneralResponse.BarriosResponse(3, 2, 1, 1),
            new InformeGeneralResponse.PerfilesResponse(4, 1, 2, 0, 1, 3, 1),
            new InformeGeneralResponse.OperadoresResponse(3, 1));
        when(service.obtener()).thenReturn(informe);

        assertThat(controller.obtener()).isEqualTo(informe);
    }

    @ParameterizedTest
    @ValueSource(strings = {"OPERADOR", "GUARDIA", "EMPRESA", "MONOTRIBUTISTA", "USUARIO"})
    @DisplayName("US-22 CA-3: un usuario que no es Administrador no puede ver el informe")
    void otrosRolesNoPueden(String rol) {
        sesionCon(rol);

        assertThatThrownBy(() -> controller.obtener()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("US-22: sin autenticación se lanza error de autenticación")
    void sinTokenDaErrorAutenticacion() {
        assertThatThrownBy(() -> controller.obtener()).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        verifyNoInteractions(service);
    }
}
