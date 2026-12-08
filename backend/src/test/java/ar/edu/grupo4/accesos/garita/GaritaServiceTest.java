package ar.edu.grupo4.accesos.garita;

import ar.edu.grupo4.accesos.common.exception.BusinessException;
import ar.edu.grupo4.accesos.common.exception.NotFoundException;
import ar.edu.grupo4.accesos.common.storage.FileStorageService;
import ar.edu.grupo4.accesos.garita.dto.BusquedaDniResponse;
import ar.edu.grupo4.accesos.garita.dto.IngresoActivoInfo;
import ar.edu.grupo4.accesos.garita.dto.MovimientoResponse;
import ar.edu.grupo4.accesos.garita.dto.VerificacionResponse;
import ar.edu.grupo4.accesos.garita.dto.VinculoResultado;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GaritaServiceTest {

    private GaritaRepository repository;
    private GaritaService service;
    private final UsuarioActual usuarioActual = mock(UsuarioActual.class);
    private final FileStorageService fileStorageService = mock(FileStorageService.class);

    @BeforeEach
    void setUp() {
        repository = mock(GaritaRepository.class);
        service = new GaritaService(repository, usuarioActual, fileStorageService);
        // El Guardia del token trabaja en el barrio 1 y su usuario es el 99
        when(usuarioActual.barrioId()).thenReturn(1L);
        when(usuarioActual.id()).thenReturn(99L);
    }

    // ── US-37: Buscar por DNI ────────────────────────────────────────────────────────

    @Test
    @DisplayName("US-37: Si el DNI no existe en ningún vínculo, lanza BusinessException")
    void buscarPorDni_cuandoNoExiste_lanzaBusinessException() {
        when(repository.buscarVinculosPorDni("99999999")).thenReturn(Collections.emptyList());

        assertThatThrownBy(() -> service.buscarPorDni("99999999"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("No se encontró un trabajador con ese DNI");
    }

    @Test
    @DisplayName("US-37: Si el DNI existe, retorna datos del trabajador y lista de vínculos")
    void buscarPorDni_cuandoExiste_retornaDatosYVinculos() {
        String dni = "30111222";
        VinculoResultado vinculo1 = new VinculoResultado(10L, 1L, "Limpiezas S.A.", "EMPRESA", "Juan", "Pérez", true);
        VinculoResultado vinculo2 = new VinculoResultado(20L, 2L, "Monotributista", "MONOTRIBUTISTA", "Juan", "Perez", false);

        when(repository.buscarVinculosPorDni(dni)).thenReturn(List.of(vinculo1, vinculo2));
        when(repository.buscarIngresoActivo(dni, 1L)).thenReturn(Optional.empty());

        BusquedaDniResponse response = service.buscarPorDni(dni);

        assertThat(response.nombre()).isEqualTo("Juan");
        assertThat(response.apellido()).isEqualTo("Pérez");
        assertThat(response.dni()).isEqualTo(dni);
        assertThat(response.tieneFoto()).isTrue();
        assertThat(response.vinculosBusqueda()).hasSize(2);
        // Cada vínculo trae sus propios datos y su foto, sin mezclarse con los del otro
        assertThat(response.vinculosBusqueda().get(1).apellido()).isEqualTo("Perez");
        assertThat(response.vinculosBusqueda().get(1).tieneFoto()).isFalse();
        assertThat(response.ingresoActivo()).isNull();
    }

    @Test
    @DisplayName("US-37: Detecta ingreso activo si el trabajador está dentro del barrio")
    void buscarPorDni_cuandoTieneIngresoActivo_retornaInfo() {
        String dni = "30111222";
        VinculoResultado vinculo = new VinculoResultado(10L, 1L, "Limpiezas S.A.", "EMPRESA", "Juan", "Pérez", false);
        IngresoActivoInfo ingreso = new IngresoActivoInfo(100L, 10L, "Limpiezas S.A.", "EMPRESA");

        when(repository.buscarVinculosPorDni(dni)).thenReturn(List.of(vinculo));
        when(repository.buscarIngresoActivo(dni, 1L)).thenReturn(Optional.of(ingreso));

        BusquedaDniResponse response = service.buscarPorDni(dni);

        assertThat(response.tieneFoto()).isFalse();
        assertThat(response.ingresoActivo()).isNotNull();
        assertThat(response.ingresoActivo().nombreVinculo()).isEqualTo("Limpiezas S.A.");
    }

    @Test
    @DisplayName("US-37: la foto se descarga cuando el id y el DNI son del mismo vínculo")
    void descargarFoto_cuandoCoincidenIdYDni_devuelveElArchivo() {
        Resource foto = new ByteArrayResource(new byte[] {1, 2, 3});
        when(repository.buscarFotoRuta(10L, "30111222")).thenReturn(Optional.of("trabajadores/10/foto.jpg"));
        when(fileStorageService.cargar("trabajadores/10/foto.jpg")).thenReturn(foto);

        assertThat(service.descargarFoto("30111222", 10L)).isSameAs(foto);
    }

    @Test
    @DisplayName("US-37: si el id no corresponde al DNI, o el vínculo no tiene foto, responde 404 y no lee archivos")
    void descargarFoto_cuandoNoCoincidenONoHayFoto_lanzaNotFound() {
        when(repository.buscarFotoRuta(10L, "99999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.descargarFoto("99999999", 10L))
                .isInstanceOf(NotFoundException.class);
        verify(fileStorageService, never()).cargar(anyString());
    }

    // ── US-38: Verificar acceso ──────────────────────────────────────────────────────

    @Test
    @DisplayName("US-38: Delega la verificación en la función PG a través del repository")
    void verificarAcceso_delegaEnRepository() {
        VerificacionResponse mockResp = new VerificacionResponse(true, "");
        when(repository.verificarAcceso(10L, 1L)).thenReturn(mockResp);

        VerificacionResponse response = service.verificarAcceso(10L);

        assertThat(response.habilitado()).isTrue();
        verify(repository).verificarAcceso(10L, 1L);
    }

    // ── US-39: Registrar ingreso ─────────────────────────────────────────────────────

    @Test
    @DisplayName("US-39: Toma bloqueo consultivo y registra ingreso cuando la verificación resulta habilitada")
    void registrarIngreso_cuandoHabilitado_registraMovimiento() {
        when(repository.verificarAcceso(10L, 1L)).thenReturn(new VerificacionResponse(true, ""));
        MovimientoResponse mockMov = new MovimientoResponse(1L, "INGRESO", OffsetDateTime.now(), "Juan Pérez", "Limpiezas S.A.");
        when(repository.registrarIngreso(10L, 1L, 99L)).thenReturn(mockMov);

        MovimientoResponse response = service.registrarIngreso(10L);

        assertThat(response.tipo()).isEqualTo("INGRESO");
        verify(repository).bloquearPorDniYBarrio(10L, 1L);
        verify(repository).registrarIngreso(10L, 1L, 99L);
    }

    @Test
    @DisplayName("US-39: Si está deshabilitado al registrar ingreso, rechaza con BusinessException tras bloquear")
    void registrarIngreso_cuandoDeshabilitado_lanzaBusinessException() {
        when(repository.verificarAcceso(10L, 1L))
                .thenReturn(new VerificacionResponse(false, "documentación vencida (ART)"));

        assertThatThrownBy(() -> service.registrarIngreso(10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("documentación vencida (ART)");

        verify(repository).bloquearPorDniYBarrio(10L, 1L);
        verify(repository, never()).registrarIngreso(anyLong(), anyLong(), anyLong());
    }

    // ── US-40: Registrar egreso ──────────────────────────────────────────────────────

    @Test
    @DisplayName("US-40: Toma bloqueo consultivo y registra egreso si el trabajador cuenta con un ingreso activo")
    void registrarEgreso_cuandoTieneIngresoActivo_registraMovimiento() {
        when(repository.buscarIngresoActivoPorTrabajador(10L, 1L)).thenReturn(Optional.of(100L));
        MovimientoResponse mockMov = new MovimientoResponse(2L, "EGRESO", OffsetDateTime.now(), "Juan Pérez", "Limpiezas S.A.");
        when(repository.registrarEgreso(10L, 1L, 99L)).thenReturn(mockMov);

        MovimientoResponse response = service.registrarEgreso(10L);

        assertThat(response.tipo()).isEqualTo("EGRESO");
        verify(repository).bloquearPorDniYBarrio(10L, 1L);
        verify(repository).registrarEgreso(10L, 1L, 99L);
    }

    @Test
    @DisplayName("US-40: Si no tiene ingreso activo, no permite egreso y lanza BusinessException tras bloquear")
    void registrarEgreso_cuandoNoTieneIngresoActivo_lanzaBusinessException() {
        when(repository.buscarIngresoActivoPorTrabajador(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registrarEgreso(10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El trabajador no tiene un ingreso activo en este barrio");

        verify(repository).bloquearPorDniYBarrio(10L, 1L);
        verify(repository, never()).registrarEgreso(anyLong(), anyLong(), anyLong());
    }

    // ── US-12: la garita espera a que termine una desactivación del barrio ─────────────

    @Test
    @DisplayName("US-12: El ingreso bloquea el barrio antes de verificar el acceso")
    void registrarIngreso_bloqueaElBarrioAntesDeVerificar() {
        when(repository.verificarAcceso(10L, 1L)).thenReturn(new VerificacionResponse(true, ""));
        when(repository.registrarIngreso(10L, 1L, 99L))
                .thenReturn(new MovimientoResponse(1L, "INGRESO", OffsetDateTime.now(), "Juan Pérez", "Limpiezas S.A."));

        service.registrarIngreso(10L);

        InOrder orden = inOrder(repository);
        orden.verify(repository).bloquearBarrio(1L);
        orden.verify(repository).verificarAcceso(10L, 1L);
        orden.verify(repository).registrarIngreso(10L, 1L, 99L);
    }

    @Test
    @DisplayName("US-12: El egreso bloquea el barrio antes de buscar el ingreso activo")
    void registrarEgreso_bloqueaElBarrioAntesDeBuscarElIngresoActivo() {
        when(repository.buscarIngresoActivoPorTrabajador(10L, 1L)).thenReturn(Optional.of(100L));
        when(repository.registrarEgreso(10L, 1L, 99L))
                .thenReturn(new MovimientoResponse(2L, "EGRESO", OffsetDateTime.now(), "Juan Pérez", "Limpiezas S.A."));

        service.registrarEgreso(10L);

        InOrder orden = inOrder(repository);
        orden.verify(repository).bloquearBarrio(1L);
        orden.verify(repository).buscarIngresoActivoPorTrabajador(10L, 1L);
        orden.verify(repository).registrarEgreso(10L, 1L, 99L);
    }
}
