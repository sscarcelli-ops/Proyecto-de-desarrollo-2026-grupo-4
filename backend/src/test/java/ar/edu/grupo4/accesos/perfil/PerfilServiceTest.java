package ar.edu.grupo4.accesos.perfil;

import ar.edu.grupo4.accesos.common.exception.BusinessException;
import ar.edu.grupo4.accesos.common.exception.NotFoundException;
import ar.edu.grupo4.accesos.common.paging.PageResponse;
import ar.edu.grupo4.accesos.common.storage.FileStorageService;
import ar.edu.grupo4.accesos.movimiento.MovimientoService;
import ar.edu.grupo4.accesos.perfil.dto.PerfilResponse;
import ar.edu.grupo4.accesos.perfil.dto.RechazarPerfilRequest;
import ar.edu.grupo4.accesos.perfil.dto.SolicitarPerfilRequest;
import ar.edu.grupo4.accesos.perfil.dto.SuspenderPerfilRequest;
import ar.edu.grupo4.accesos.usuario.Usuario;
import ar.edu.grupo4.accesos.usuario.UsuarioService;
import ar.edu.grupo4.accesos.trabajador.TrabajadorService;
import ar.edu.grupo4.accesos.trabajador.dto.MonotributistaPerfilModificarRequest;
import ar.edu.grupo4.accesos.trabajador.dto.MonotributistaPerfilResponse;
import ar.edu.grupo4.accesos.trabajador.dto.TrabajadorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerfilServiceTest {

    @Mock
    private PerfilRepository perfilRepository;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private TrabajadorService trabajadorService;

    @Mock
    private MovimientoService movimientoService;


    @InjectMocks
    private PerfilService perfilService;

    private Usuario usuario;
    private MockMultipartFile constanciaPdf;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setEmail("usuario@test.com");
        usuario.setPasswordHash("hashBcrypt");
        usuario.setId(10L);
        constanciaPdf = new MockMultipartFile(
            "constancia", "constancia.pdf", "application/pdf", "%PDF-1.4 prueba".getBytes()
        );
    }

    @Test
    @DisplayName("solicitar perfil Empresa con datos válidos crea solicitud Pendiente")
    void solicitarEmpresaValida() {
        when(usuarioService.buscarPorId(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.existsByUsuarioId(10L)).thenReturn(false);
        when(perfilRepository.existsByCuitCuil("30-11223344-5")).thenReturn(false);
        when(fileStorageService.guardar(eq(constanciaPdf), any())).thenReturn("perfiles/10/constancia/uuid.pdf");
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(inv -> {
            Perfil p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.EMPRESA,
            "30-11223344-5",
            "Mi Empresa S.A.",
            null, null, null, null,
            "1122334455",
            constanciaPdf
        );

        PerfilResponse res = perfilService.solicitar(10L, req);

        assertThat(res.id()).isEqualTo(1L);
        assertThat(res.tipo()).isEqualTo(TipoPerfil.EMPRESA);
        assertThat(res.estado()).isEqualTo(EstadoPerfil.PENDIENTE);
        assertThat(res.cuitCuil()).isEqualTo("30-11223344-5");
        assertThat(res.razonSocial()).isEqualTo("Mi Empresa S.A.");
        verify(perfilRepository).saveAndFlush(any(Perfil.class));
    }

    @Test
    @DisplayName("solicitar perfil Monotributista con datos válidos crea solicitud Pendiente")
    void solicitarMonotributistaValido() {
        when(usuarioService.buscarPorId(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.existsByUsuarioId(10L)).thenReturn(false);
        when(perfilRepository.existsByCuitCuil("20-33445566-7")).thenReturn(false);
        when(perfilRepository.existsByDniTitularAndTipo("33445566", TipoPerfil.MONOTRIBUTISTA)).thenReturn(false);
        when(fileStorageService.guardar(eq(constanciaPdf), any())).thenReturn("perfiles/10/constancia/uuid.pdf");
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(inv -> {
            Perfil p = inv.getArgument(0);
            p.setId(2L);
            return p;
        });

        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.MONOTRIBUTISTA,
            null, null,
            "20-33445566-7",
            "Carlos",
            "Gómez",
            "33445566",
            null,
            constanciaPdf
        );

        PerfilResponse res = perfilService.solicitar(10L, req);

        assertThat(res.id()).isEqualTo(2L);
        assertThat(res.tipo()).isEqualTo(TipoPerfil.MONOTRIBUTISTA);
        assertThat(res.estado()).isEqualTo(EstadoPerfil.PENDIENTE);
        assertThat(res.nombre()).isEqualTo("Carlos");
        assertThat(res.apellido()).isEqualTo("Gómez");
        verify(perfilRepository).saveAndFlush(any(Perfil.class));
    }

    @Test
    @DisplayName("si la base rechaza la solicitud, se borra la constancia ya guardada")
    void fallaAlGuardarBorraConstancia() {
        when(usuarioService.buscarPorId(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.existsByUsuarioId(10L)).thenReturn(false);
        when(perfilRepository.existsByCuitCuil("30-11223344-5")).thenReturn(false);
        when(fileStorageService.guardar(eq(constanciaPdf), any())).thenReturn("perfiles/10/constancia/uuid.pdf");
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenThrow(new RuntimeException("DB error"));

        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.EMPRESA,
            "30-11223344-5",
            "Mi Empresa S.A.",
            null, null, null, null,
            "1122334455",
            constanciaPdf
        );

        assertThatThrownBy(() -> perfilService.solicitar(10L, req))
            .isInstanceOf(RuntimeException.class)
            .hasMessage("DB error");

        verify(fileStorageService).eliminar("perfiles/10/constancia/uuid.pdf");
    }

    @Test
    @DisplayName("solicitar con CUIT duplicado lanza BusinessException con 400 (CA-3)")
    void rechazaCuitDuplicado() {
        when(usuarioService.buscarPorId(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.existsByUsuarioId(10L)).thenReturn(false);
        when(perfilRepository.existsByCuitCuil("30-11223344-5")).thenReturn(true);

        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.EMPRESA,
            "30-11223344-5",
            "Empresa S.A.",
            null, null, null, null, null,
            constanciaPdf
        );

        assertThatThrownBy(() -> perfilService.solicitar(10L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Este CUIT ya se encuentra registrado");
    }

    @Test
    @DisplayName("solicitar Monotributista con DNI duplicado lanza BusinessException (CA-3)")
    void rechazaDniDuplicado() {
        when(usuarioService.buscarPorId(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.existsByUsuarioId(10L)).thenReturn(false);
        when(perfilRepository.existsByCuitCuil("20-33445566-7")).thenReturn(false);
        when(perfilRepository.existsByDniTitularAndTipo("33445566", TipoPerfil.MONOTRIBUTISTA)).thenReturn(true);

        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.MONOTRIBUTISTA,
            null, null,
            "20-33445566-7",
            "Carlos",
            "Gómez",
            "33445566",
            null,
            constanciaPdf
        );

        assertThatThrownBy(() -> perfilService.solicitar(10L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Este DNI ya está asociado a un Monotributista");
    }

    @Test
    @DisplayName("usuario que ya tiene solicitud pendiente no puede enviar otra (CA-6)")
    void rechazaSegundaSolicitud() {
        when(usuarioService.buscarPorId(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.existsByUsuarioId(10L)).thenReturn(true);

        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.EMPRESA,
            "30-11223344-5",
            "Empresa S.A.",
            null, null, null, null, null,
            constanciaPdf
        );

        assertThatThrownBy(() -> perfilService.solicitar(10L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Ya posees una solicitud de perfil registrada");
    }

    @Test
    @DisplayName("solicitar sin constancia o formato no PDF lanza BusinessException (CA-4)")
    void rechazaConstanciaInvalida() {
        when(usuarioService.buscarPorId(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.existsByUsuarioId(10L)).thenReturn(false);

        MockMultipartFile noPdf = new MockMultipartFile(
            "constancia", "foto.png", "image/png", "bytes".getBytes()
        );

        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.EMPRESA,
            "30-11223344-5",
            "Empresa S.A.",
            null, null, null, null, null,
            noPdf
        );
        // La validación del tipo real es la común de T-05 (probada en DiscoFileStorageServiceTest)
        doThrow(new BusinessException("ARCHIVO_FORMATO", "El archivo debe ser un PDF de hasta 8 MB"))
            .when(fileStorageService).validarPdf(noPdf);

        assertThatThrownBy(() -> perfilService.solicitar(10L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("El archivo debe ser un PDF de hasta 8 MB");
        verify(fileStorageService).validarPdf(noPdf);
    }

    // =========================================================================
    // US-18 TESTS
    // =========================================================================

    // ── US-09: Corregir y reenviar una solicitud rechazada ───────────────────────────

    private Perfil rechazadaEmpresa() {
        Perfil p = new Perfil();
        p.setId(70L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.EMPRESA);
        p.setEstado(EstadoPerfil.RECHAZADO);
        p.setCuitCuil("30-11223344-5");
        p.setRazonSocial("Mi Empresa");
        p.setTelefono("1122334455");
        p.setConstanciaRuta("perfiles/10/constancia/vieja.pdf");
        p.setMotivoRechazo("La razón social no coincide con la constancia");
        return p;
    }

    private SolicitarPerfilRequest correccionEmpresa(String razonSocial, MockMultipartFile constancia) {
        return new SolicitarPerfilRequest(
            TipoPerfil.EMPRESA, "30-11223344-5", razonSocial, null, null, null, null, null, constancia);
    }

    @Test
    @DisplayName("US-09 CA-2: corregir una solicitud rechazada la deja Pendiente, sin motivo y con los datos nuevos")
    void reenviar_rechazada_vuelveAPendiente() {
        Perfil p = rechazadaEmpresa();
        when(perfilRepository.findByUsuarioId(10L)).thenReturn(Optional.of(p));
        when(perfilRepository.existsByCuitCuilAndIdNot("30-11223344-5", 70L)).thenReturn(false);
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        PerfilResponse res = perfilService.reenviar(10L, correccionEmpresa("  Mi Empresa S.A.  ", null));

        assertThat(res.estado()).isEqualTo(EstadoPerfil.PENDIENTE);
        assertThat(res.razonSocial()).isEqualTo("Mi Empresa S.A.");
        assertThat(res.motivoRechazo()).isNull();
        assertThat(p.getResueltoEn()).isNull();
        // Sin teléfono en la corrección: se borra (es opcional)
        assertThat(res.telefono()).isNull();
        // Sin archivo nuevo, queda la constancia anterior
        assertThat(p.getConstanciaRuta()).isEqualTo("perfiles/10/constancia/vieja.pdf");
        verify(fileStorageService, never()).guardar(any(), any());
        verify(fileStorageService, never()).eliminar(any());
    }

    @Test
    @DisplayName("US-09 CA-2: con una constancia nueva se guarda y se borra la anterior")
    void reenviar_conConstanciaNueva_reemplazaLaAnterior() {
        Perfil p = rechazadaEmpresa();
        when(perfilRepository.findByUsuarioId(10L)).thenReturn(Optional.of(p));
        when(perfilRepository.existsByCuitCuilAndIdNot("30-11223344-5", 70L)).thenReturn(false);
        when(fileStorageService.guardar(eq(constanciaPdf), any())).thenReturn("perfiles/10/constancia/nueva.pdf");
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        perfilService.reenviar(10L, correccionEmpresa("Mi Empresa S.A.", constanciaPdf));

        verify(fileStorageService).validarPdf(constanciaPdf);
        assertThat(p.getConstanciaRuta()).isEqualTo("perfiles/10/constancia/nueva.pdf");
        verify(fileStorageService).eliminar("perfiles/10/constancia/vieja.pdf");
    }

    @Test
    @DisplayName("US-09 CA-3: con datos inválidos no se reenvía y la solicitud sigue rechazada")
    void reenviar_datosInvalidos_noReenvia() {
        Perfil p = rechazadaEmpresa();
        when(perfilRepository.findByUsuarioId(10L)).thenReturn(Optional.of(p));
        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.EMPRESA, "30-ABC", "Mi Empresa S.A.", null, null, null, null, null, null);

        assertThatThrownBy(() -> perfilService.reenviar(10L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Formato de CUIT no válido");
        assertThat(p.getEstado()).isEqualTo(EstadoPerfil.RECHAZADO);
        verify(perfilRepository, never()).saveAndFlush(any(Perfil.class));
    }

    @Test
    @DisplayName("US-09 CA-3: un CUIT que ya tiene otra cuenta no se acepta (el propio sí)")
    void reenviar_cuitDeOtraCuenta_rechaza() {
        when(perfilRepository.findByUsuarioId(10L)).thenReturn(Optional.of(rechazadaEmpresa()));
        when(perfilRepository.existsByCuitCuilAndIdNot("30-11223344-5", 70L)).thenReturn(true);

        assertThatThrownBy(() -> perfilService.reenviar(10L, correccionEmpresa("Mi Empresa S.A.", null)))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Este CUIT ya se encuentra registrado");
    }

    @Test
    @DisplayName("US-09: solo se reenvía una solicitud rechazada")
    void reenviar_noRechazada_rechaza() {
        Perfil p = rechazadaEmpresa();
        p.setEstado(EstadoPerfil.PENDIENTE);
        when(perfilRepository.findByUsuarioId(10L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> perfilService.reenviar(10L, correccionEmpresa("Mi Empresa S.A.", null)))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Solo se puede corregir y reenviar una solicitud rechazada");
    }

    @Test
    @DisplayName("US-09: al corregir no se puede cambiar de Empresa a Monotributista")
    void reenviar_otroTipo_rechaza() {
        when(perfilRepository.findByUsuarioId(10L)).thenReturn(Optional.of(rechazadaEmpresa()));
        SolicitarPerfilRequest req = new SolicitarPerfilRequest(
            TipoPerfil.MONOTRIBUTISTA, null, null, "20-30111222-3", "Ana", "Paz", "30111222", null, null);

        assertThatThrownBy(() -> perfilService.reenviar(10L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("No se puede cambiar el tipo de perfil de la solicitud");
    }

    @Test
    @DisplayName("US-09: una cuenta sin solicitud no tiene nada que reenviar")
    void reenviar_sinSolicitud_lanzaNotFound() {
        when(perfilRepository.findByUsuarioId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> perfilService.reenviar(10L, correccionEmpresa("Mi Empresa S.A.", null)))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("US-18: listar perfiles paginados devuelve PageResponse")
    void listarPerfilesPaginados() {
        Perfil p = new Perfil();
        p.setId(1L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.EMPRESA);
        p.setRazonSocial("Constructora Test");
        p.setCuitCuil("30-11223344-5");
        p.setEstado(EstadoPerfil.PENDIENTE);

        Pageable pageable = PageRequest.of(0, 10);
        when(perfilRepository.listarConFiltros(null, "test", pageable))
            .thenReturn(new PageImpl<>(List.of(p), pageable, 1));

        PageResponse<PerfilResponse> resultado = perfilService.listar(null, "test", pageable);

        assertThat(resultado.totalElements()).isEqualTo(1);
        assertThat(resultado.content()).hasSize(1);
        assertThat(resultado.content().get(0).razonSocial()).isEqualTo("Constructora Test");
    }

    @Test
    @DisplayName("US-18: búsqueda con porcentaje escapa el comodín para no traer todo")
    void listarPerfilesEscapaPorcentaje() {
        Pageable pageable = PageRequest.of(0, 10);
        when(perfilRepository.listarConFiltros(null, "\\%", pageable))
            .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        PageResponse<PerfilResponse> resultado = perfilService.listar(null, "%", pageable);

        assertThat(resultado.totalElements()).isZero();
        verify(perfilRepository).listarConFiltros(null, "\\%", pageable);
    }

    @Test
    @DisplayName("US-18: obtener perfil por ID existente devuelve PerfilResponse")
    void obtenerPorIdExistente() {
        Perfil p = new Perfil();
        p.setId(5L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.MONOTRIBUTISTA);
        p.setNombre("Mario");
        p.setApellido("Bros");
        p.setCuitCuil("20-11223344-5");

        when(perfilRepository.findById(5L)).thenReturn(Optional.of(p));

        PerfilResponse res = perfilService.obtenerPorId(5L);

        assertThat(res.id()).isEqualTo(5L);
        assertThat(res.nombre()).isEqualTo("Mario");
        assertThat(res.email()).isEqualTo("usuario@test.com");
    }

    @Test
    @DisplayName("US-18: obtener perfil por ID inexistente lanza NotFoundException")
    void obtenerPorIdInexistente() {
        when(perfilRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> perfilService.obtenerPorId(99L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("US-18: obtener constancia devuelve el recurso del storage")
    void obtenerConstanciaValida() {
        Perfil p = new Perfil();
        p.setId(1L);
        p.setConstanciaRuta("perfiles/1/constancia/file.pdf");

        Resource recursoMock = new ByteArrayResource("%PDF test".getBytes());
        when(perfilRepository.findById(1L)).thenReturn(Optional.of(p));
        when(fileStorageService.cargar("perfiles/1/constancia/file.pdf")).thenReturn(recursoMock);

        Resource res = perfilService.obtenerConstancia(1L);

        assertThat(res).isNotNull();
        assertThat(res).isSameAs(recursoMock);
    }

    // =========================================================================
    // US-20 TESTS
    // =========================================================================

    @Test
    @DisplayName("US-20: aprobar solicitud delega en UsuarioService asignarRol y cerrarSesiones")
    void aprobarSolicitudEmpresaExitosa() {
        Perfil p = new Perfil();
        p.setId(100L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.EMPRESA);
        p.setEstado(EstadoPerfil.PENDIENTE);
        p.setCuitCuil("30-99887766-5");

        when(perfilRepository.findById(100L)).thenReturn(Optional.of(p));
        when(perfilRepository.save(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        PerfilResponse res = perfilService.aprobar(100L);

        assertThat(res.estado()).isEqualTo(EstadoPerfil.APROBADO);
        verify(usuarioService).asignarRol(10L, "EMPRESA");
        verify(usuarioService).cerrarSesiones(10L);
        verify(perfilRepository).save(p);
        verifyNoInteractions(trabajadorService);
    }

    @Test
    @DisplayName("US-23 / CA-1: aprobar solicitud Monotributista crea automáticamente su registro como trabajador")
    void aprobarSolicitudMonotributistaCreaTrabajadorAutomatico() {
        Perfil p = new Perfil();
        p.setId(200L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.MONOTRIBUTISTA);
        p.setEstado(EstadoPerfil.PENDIENTE);
        p.setCuitCuil("20-33222111-1");
        p.setNombre("Paula");
        p.setApellido("Pendiente");
        p.setDniTitular("33222111");

        when(perfilRepository.findById(200L)).thenReturn(Optional.of(p));
        when(perfilRepository.save(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        PerfilResponse res = perfilService.aprobar(200L);

        assertThat(res.estado()).isEqualTo(EstadoPerfil.APROBADO);
        verify(usuarioService).asignarRol(10L, "MONOTRIBUTISTA");
        verify(usuarioService).cerrarSesiones(10L);
        verify(perfilRepository).save(p);
        verify(trabajadorService).registrarMonotributista(200L, "Paula", "Pendiente", "33222111");
    }


    @Test
    @DisplayName("US-20: aprobar solicitud que no está pendiente lanza BusinessException")
    void aprobarSolicitudNoPendienteFalla() {
        Perfil p = new Perfil();
        p.setId(100L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.EMPRESA);
        p.setEstado(EstadoPerfil.APROBADO);

        when(perfilRepository.findById(100L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> perfilService.aprobar(100L))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Solo se pueden aprobar solicitudes en estado pendiente");
    }

    @Test
    @DisplayName("US-20: rechazar solicitud pendiente con motivo pasa a RECHAZADO y guarda motivo")
    void rechazarSolicitudExitosa() {
        Perfil p = new Perfil();
        p.setId(101L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.MONOTRIBUTISTA);
        p.setEstado(EstadoPerfil.PENDIENTE);
        p.setCuitCuil("20-99887766-5");

        when(perfilRepository.findById(101L)).thenReturn(Optional.of(p));
        when(perfilRepository.save(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        RechazarPerfilRequest req = new RechazarPerfilRequest("Constancia ilegible");
        PerfilResponse res = perfilService.rechazar(101L, req);

        assertThat(res.estado()).isEqualTo(EstadoPerfil.RECHAZADO);
        assertThat(res.motivoRechazo()).isEqualTo("Constancia ilegible");
        verify(perfilRepository).save(p);
    }

    @Test
    @DisplayName("US-20: rechazar solicitud sin motivo obligatorio lanza BusinessException")
    void rechazarSinMotivoFalla() {
        RechazarPerfilRequest req = new RechazarPerfilRequest("   ");

        assertThatThrownBy(() -> perfilService.rechazar(101L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("El motivo de rechazo es obligatorio");
    }

    @Test
    @DisplayName("US-20: rechazar solicitud que no está pendiente lanza BusinessException")
    void rechazarSolicitudNoPendienteFalla() {
        Perfil p = new Perfil();
        p.setId(101L);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.MONOTRIBUTISTA);
        p.setEstado(EstadoPerfil.RECHAZADO);

        when(perfilRepository.findById(101L)).thenReturn(Optional.of(p));

        RechazarPerfilRequest req = new RechazarPerfilRequest("Nuevo motivo");
        assertThatThrownBy(() -> perfilService.rechazar(101L, req))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Solo se pueden rechazar solicitudes en estado pendiente");
    }

    // ========================================================================================
    // US-24: Perfil propio del Monotributista
    // ========================================================================================

    @Test
    @DisplayName("US-24 CA-1: obtenerPerfilMonotributista retorna los datos fiscales y operativos del trabajador")
    void obtenerPerfilMonotributistaOk() {
        Perfil p = new Perfil();
        p.setId(200L);
        p.setTipo(TipoPerfil.MONOTRIBUTISTA);
        p.setEstado(EstadoPerfil.APROBADO);
        p.setCuitCuil("27-33222111-1");
        p.setNombre("Paula");
        p.setApellido("Pendiente");
        p.setDniTitular("33222111");
        p.setTelefono("1122334455");

        TrabajadorResponse tResp = new TrabajadorResponse(
            50L, "Paula", "Pendiente", "33222111",
            "PENDIENTE_CARGA", false, false, List.of(), null
        );

        when(perfilRepository.findById(200L)).thenReturn(Optional.of(p));
        when(trabajadorService.obtenerPorPerfilId(200L)).thenReturn(tResp);

        MonotributistaPerfilResponse res = perfilService.obtenerPerfilMonotributista(200L);

        assertThat(res.perfilId()).isEqualTo(200L);
        assertThat(res.trabajadorId()).isEqualTo(50L);
        assertThat(res.nombre()).isEqualTo("Paula");
        assertThat(res.cuil()).isEqualTo("27-33222111-1");
        assertThat(res.telefono()).isEqualTo("1122334455");
        assertThat(res.estadoDocumental()).isEqualTo("PENDIENTE_CARGA");
    }

    @Test
    @DisplayName("US-24: obtenerPerfilMonotributista falla con 403 si el perfil es de tipo EMPRESA")
    void obtenerPerfilMonotributistaFallaSiEsEmpresa() {
        Perfil p = new Perfil();
        p.setId(201L);
        p.setTipo(TipoPerfil.EMPRESA);

        when(perfilRepository.findById(201L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> perfilService.obtenerPerfilMonotributista(201L))
            .isInstanceOf(BusinessException.class)
            .hasMessage("El perfil no corresponde a un Monotributista");
    }

    @Test
    @DisplayName("US-24 CA-6: modificarPerfilMonotributista actualiza Perfil y sincroniza con Trabajador")
    void modificarPerfilMonotributistaSincronizaConTrabajador() {
        Perfil p = new Perfil();
        p.setId(200L);
        p.setTipo(TipoPerfil.MONOTRIBUTISTA);
        p.setEstado(EstadoPerfil.APROBADO);
        p.setCuitCuil("27-33222111-1");
        p.setNombre("Paula");
        p.setApellido("Pendiente");
        p.setDniTitular("33222111");

        when(perfilRepository.findById(200L)).thenReturn(Optional.of(p));
        when(perfilRepository.save(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        TrabajadorResponse tResp = new TrabajadorResponse(
            50L, "Paula Andrea", "Gómez", "33222111",
            "PENDIENTE_CARGA", false, false, List.of(), null
        );
        when(trabajadorService.obtenerPorPerfilId(200L)).thenReturn(tResp);

        MonotributistaPerfilModificarRequest req = new MonotributistaPerfilModificarRequest(
            "Paula Andrea", "Gómez"
        );

        MonotributistaPerfilResponse res = perfilService.modificarPerfilMonotributista(200L, req);

        assertThat(p.getNombre()).isEqualTo("Paula Andrea");
        assertThat(p.getApellido()).isEqualTo("Gómez");
        assertThat(p.getCuitCuil()).isEqualTo("27-33222111-1"); // Inmutable
        assertThat(p.getDniTitular()).isEqualTo("33222111");    // Inmutable

        verify(perfilRepository).save(p);
        verify(trabajadorService).sincronizarDatosMonotributista(200L, "Paula Andrea", "Gómez");
        assertThat(res.nombre()).isEqualTo("Paula Andrea");
        assertThat(res.apellido()).isEqualTo("Gómez");
    }
    // ── US-21: Suspender y reactivar ─────────────────────────────────────────────────

    private Perfil perfilEnEstado(Long id, EstadoPerfil estado) {
        Perfil p = new Perfil();
        p.setId(id);
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.EMPRESA);
        p.setEstado(estado);
        p.setCuitCuil("30-71234567-1");
        p.setRazonSocial("Limpiezas del Norte S.A.");
        return p;
    }

    @Test
    @DisplayName("US-21 CA-1 y CA-2: suspender un perfil aprobado lo deja Suspendido con el motivo y registra los egresos automáticos")
    void suspender_aprobado_quedaSuspendidoYRegistraEgresos() {
        Perfil p = perfilEnEstado(300L, EstadoPerfil.APROBADO);
        when(perfilRepository.findByIdForUpdate(300L)).thenReturn(Optional.of(p));
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        PerfilResponse res = perfilService.suspender(300L, new SuspenderPerfilRequest("  Póliza adulterada  "));

        assertThat(res.estado()).isEqualTo(EstadoPerfil.SUSPENDIDO);
        assertThat(res.motivoSuspension()).isEqualTo("Póliza adulterada");
        verify(movimientoService).registrarEgresosAutomaticosDePerfil(300L,
            "Egreso automático por suspensión de Empresa o Monotributista");
    }

    @Test
    @DisplayName("US-21: el motivo de la suspensión es opcional")
    void suspender_sinMotivo_quedaSuspendidoSinMotivo() {
        Perfil p = perfilEnEstado(301L, EstadoPerfil.APROBADO);
        when(perfilRepository.findByIdForUpdate(301L)).thenReturn(Optional.of(p));
        when(perfilRepository.saveAndFlush(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        PerfilResponse res = perfilService.suspender(301L, null);

        assertThat(res.estado()).isEqualTo(EstadoPerfil.SUSPENDIDO);
        assertThat(res.motivoSuspension()).isNull();
    }

    @Test
    @DisplayName("US-21: solo se suspende un perfil aprobado; no se registra ningún egreso")
    void suspender_noAprobado_rechazaSinRegistrarEgresos() {
        when(perfilRepository.findByIdForUpdate(302L))
            .thenReturn(Optional.of(perfilEnEstado(302L, EstadoPerfil.PENDIENTE)));

        assertThatThrownBy(() -> perfilService.suspender(302L, new SuspenderPerfilRequest(null)))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Solo se puede suspender una Empresa o Monotributista aprobado");
        verify(movimientoService, never()).registrarEgresosAutomaticosDePerfil(anyLong(), anyString());
        verify(perfilRepository, never()).saveAndFlush(any(Perfil.class));
    }

    @Test
    @DisplayName("US-21: suspender un perfil que no existe responde como inexistente")
    void suspender_inexistente_lanzaNotFound() {
        when(perfilRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> perfilService.suspender(999L, null)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(movimientoService);
    }

    @Test
    @DisplayName("US-21 CA-4: reactivar vuelve a Aprobado sin tocar las habilitaciones por barrio ni el historial")
    void reactivar_suspendido_vuelveAAprobado() {
        Perfil p = perfilEnEstado(303L, EstadoPerfil.SUSPENDIDO);
        p.setMotivoSuspension("Póliza adulterada");
        when(perfilRepository.findByIdForUpdate(303L)).thenReturn(Optional.of(p));
        when(perfilRepository.save(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        PerfilResponse res = perfilService.reactivar(303L);

        assertThat(res.estado()).isEqualTo(EstadoPerfil.APROBADO);
        assertThat(res.motivoSuspension()).isNull();
        verify(perfilRepository, never()).deshabilitarEnBarrio(anyLong(), anyLong());
        verifyNoInteractions(movimientoService);
    }

    @Test
    @DisplayName("US-21: solo se reactiva un perfil suspendido")
    void reactivar_noSuspendido_rechaza() {
        when(perfilRepository.findByIdForUpdate(304L))
            .thenReturn(Optional.of(perfilEnEstado(304L, EstadoPerfil.APROBADO)));

        assertThatThrownBy(() -> perfilService.reactivar(304L))
            .isInstanceOf(BusinessException.class)
            .hasMessage("Solo se puede reactivar una Empresa o Monotributista suspendido");
        verify(perfilRepository, never()).save(any(Perfil.class));
    }
}
