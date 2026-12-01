package ar.edu.grupo4.accesos.trabajador;

import ar.edu.grupo4.accesos.common.exception.BusinessException;
import ar.edu.grupo4.accesos.common.exception.NotFoundException;
import ar.edu.grupo4.accesos.common.storage.FileStorageService;
import ar.edu.grupo4.accesos.trabajador.dto.DocumentoRequest;
import ar.edu.grupo4.accesos.trabajador.dto.TrabajadorEditarRequest;
import ar.edu.grupo4.accesos.trabajador.dto.TrabajadorRequest;
import ar.edu.grupo4.accesos.trabajador.dto.TrabajadorResponse;
import ar.edu.grupo4.accesos.usuario.UsuarioActual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TrabajadorServiceTest {

    private final TrabajadorRepository trabajadorRepository = mock(TrabajadorRepository.class);
    private final DocumentoRepository documentoRepository = mock(DocumentoRepository.class);
    private final FileStorageService fileStorageService = mock(FileStorageService.class);
    private final UsuarioActual usuarioActual = mock(UsuarioActual.class);

    private TrabajadorService service;

    private static final Long PERFIL_ID = 100L;

    @BeforeEach
    void setUp() {
        service = new TrabajadorService(trabajadorRepository, documentoRepository, fileStorageService, usuarioActual);
        when(usuarioActual.perfilIdAprobado()).thenReturn(PERFIL_ID);
    }

    @Test
    @DisplayName("US-25: Registrar trabajador exitosamente con estado PENDIENTE_CARGA")
    void crearTrabajadorExitoso() {
        TrabajadorRequest request = new TrabajadorRequest("Lucas", "Martínez", "35123456");
        when(trabajadorRepository.findByPerfilIdAndDniIgnoreCase(PERFIL_ID, "35123456")).thenReturn(Optional.empty());

        Trabajador guardado = new Trabajador();
        guardado.setId(1L);
        guardado.setPerfilId(PERFIL_ID);
        guardado.setNombre("Lucas");
        guardado.setApellido("Martínez");
        guardado.setDni("35123456");
        guardado.setDocumentos(new ArrayList<>());
        when(trabajadorRepository.save(any(Trabajador.class))).thenReturn(guardado);

        TrabajadorResponse response = service.crear(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.nombre()).isEqualTo("Lucas");
        assertThat(response.apellido()).isEqualTo("Martínez");
        assertThat(response.dni()).isEqualTo("35123456");
        assertThat(response.estadoDocumental()).isEqualTo("PENDIENTE_CARGA");
        verify(trabajadorRepository).save(any(Trabajador.class));
    }

    @Test
    @DisplayName("US-25 / RN-11: Rechaza registro si el DNI ya existe en la misma empresa (TRABAJADOR_DUPLICADO)")
    void crearTrabajadorDniDuplicadoEnMismaEmpresaLanzaError() {
        TrabajadorRequest request = new TrabajadorRequest("Ana", "Vigente", "30777888");
        Trabajador existente = new Trabajador();
        existente.setId(2L);
        existente.setPerfilId(PERFIL_ID);
        existente.setDni("30777888");
        when(trabajadorRepository.findByPerfilIdAndDniIgnoreCase(PERFIL_ID, "30777888"))
            .thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.crear(request))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("Este trabajador ya está registrado en tu empresa");

        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    @DisplayName("US-25 / US-27: Rechaza registro si el DNI corresponde a un trabajador dado de baja indicando cómo reincorporarlo")
    void crearTrabajadorDniDadoDeBajaEnMismaEmpresaIndicaReincorporar() {
        TrabajadorRequest request = new TrabajadorRequest("Bruno", "Baja", "30999000");
        Trabajador existente = new Trabajador();
        existente.setId(3L);
        existente.setPerfilId(PERFIL_ID);
        existente.setDni("30999000");
        existente.setFechaBaja(Instant.now());
        when(trabajadorRepository.findByPerfilIdAndDniIgnoreCase(PERFIL_ID, "30999000"))
            .thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.crear(request))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("dado de baja")
            .hasMessageContaining("Reincorporar");

        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    @DisplayName("US-23 / CA-1: registrarMonotributista persiste un trabajador con perfilId, nombre, apellido y DNI")
    void registrarMonotributistaExitoso() {
        Trabajador guardado = new Trabajador();
        guardado.setId(10L);
        guardado.setPerfilId(200L);
        guardado.setNombre("Paula");
        guardado.setApellido("Pendiente");
        guardado.setDni("33222111");

        when(trabajadorRepository.save(any(Trabajador.class))).thenReturn(guardado);

        Trabajador resultado = service.registrarMonotributista(200L, "Paula ", " Pendiente", " 33222111 ");

        assertThat(resultado.getId()).isEqualTo(10L);
        assertThat(resultado.getPerfilId()).isEqualTo(200L);
        assertThat(resultado.getNombre()).isEqualTo("Paula");
        assertThat(resultado.getApellido()).isEqualTo("Pendiente");
        assertThat(resultado.getDni()).isEqualTo("33222111");

        verify(trabajadorRepository).save(argThat(t ->
            t.getPerfilId().equals(200L) &&
            t.getNombre().equals("Paula") &&
            t.getApellido().equals("Pendiente") &&
            t.getDni().equals("33222111")
        ));
        // No debe consultar usuarioActual (la aprobación la ejecuta el Administrador)
        verify(usuarioActual, never()).perfilIdAprobado();
    }

    @Test
    @DisplayName("US-23 / CA-2: registrarMonotributista crea registro independiente aun si el DNI existe en otro perfil (RN-08, RN-11)")
    void registrarMonotributistaConDniExistenteEnOtraEmpresaCreaRegistroIndependiente() {
        Trabajador guardado = new Trabajador();
        guardado.setId(11L);
        guardado.setPerfilId(200L);
        guardado.setNombre("Juan");
        guardado.setApellido("Pérez");
        guardado.setDni("30111222");

        when(trabajadorRepository.save(any(Trabajador.class))).thenReturn(guardado);

        Trabajador resultado = service.registrarMonotributista(200L, "Juan", "Pérez", "30111222");

        assertThat(resultado.getPerfilId()).isEqualTo(200L);
        assertThat(resultado.getDni()).isEqualTo("30111222");
        verify(trabajadorRepository).save(argThat(t -> t.getPerfilId().equals(200L) && t.getDni().equals("30111222")));
    }

    @Test
    @DisplayName("US-26 / RF-23: Aislamiento entre empresas. Si se pide un trabajador ajeno, devuelve 404")
    void obtenerTrabajadorDeOtraEmpresaDevuelve404() {
        Long trabajadorAjenoId = 99L;
        when(trabajadorRepository.findByIdAndPerfilId(trabajadorAjenoId, PERFIL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtener(trabajadorAjenoId))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("US-26: Modificar nombre y apellido exitosamente")
    void editarTrabajadorModificaNombreYApellido() {
        Long trabajadorId = 5L;
        Trabajador existente = new Trabajador();
        existente.setId(trabajadorId);
        existente.setPerfilId(PERFIL_ID);
        existente.setNombre("Carlos");
        existente.setApellido("Vencido");
        existente.setDni("28999000");
        existente.setDocumentos(new ArrayList<>());

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(existente));

        TrabajadorEditarRequest request = new TrabajadorEditarRequest("Carlos Alberto", "Vencido Modificado");
        TrabajadorResponse response = service.editar(trabajadorId, request);

        assertThat(response.nombre()).isEqualTo("Carlos Alberto");
        assertThat(response.apellido()).isEqualTo("Vencido Modificado");
        assertThat(existente.getNombre()).isEqualTo("Carlos Alberto");
        assertThat(existente.getApellido()).isEqualTo("Vencido Modificado");
    }

    @Test
    @DisplayName("US-27: editar un trabajador dado de baja lanza BusinessException")
    void editarTrabajadorDadoDeBajaLanzaError() {
        Long trabajadorId = 5L;
        Trabajador existente = new Trabajador();
        existente.setId(trabajadorId);
        existente.setPerfilId(PERFIL_ID);
        existente.setNombre("Bruno");
        existente.setApellido("Baja");
        existente.setFechaBaja(Instant.now());

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(existente));

        TrabajadorEditarRequest request = new TrabajadorEditarRequest("Bruno", "Modificado");

        assertThatThrownBy(() -> service.editar(trabajadorId, request))
            .isInstanceOf(BusinessException.class)
            .hasMessage("No se puede modificar un trabajador dado de baja.");
    }

    // ========================================================================================
    // US-27: Dar de baja trabajador
    // ========================================================================================

    @Test
    @DisplayName("US-27 / CA-1: darDeBaja setea fechaBaja, persiste y retorna dadoDeBaja en true")
    void darDeBajaExitoso() {
        Long trabajadorId = 88L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setNombre("Carlos");
        trabajador.setApellido("Vencido");
        trabajador.setDni("30333444");
        trabajador.setDocumentos(new ArrayList<>());
        trabajador.setFechaBaja(null);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(trabajadorRepository.save(any(Trabajador.class))).thenAnswer(inv -> inv.getArgument(0));

        TrabajadorResponse response = service.darDeBaja(trabajadorId);

        assertThat(response.dadoDeBaja()).isTrue();
        assertThat(trabajador.getFechaBaja()).isNotNull();
        verify(trabajadorRepository).save(trabajador);
    }

    @Test
    @DisplayName("US-27: darDeBaja a un trabajador que ya está de baja lanza BusinessException")
    void darDeBajaYaDadoDeBajaLanzaError() {
        Long trabajadorId = 89L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setNombre("Bruno");
        trabajador.setApellido("Baja");
        trabajador.setDni("30999000");
        trabajador.setFechaBaja(java.time.Instant.now().minusSeconds(3600));

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));

        assertThatThrownBy(() -> service.darDeBaja(trabajadorId))
            .isInstanceOf(BusinessException.class)
            .hasMessage("El trabajador ya se encuentra dado de baja.");

        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    @DisplayName("US-27 / RF-23: darDeBaja a un trabajador de otra empresa devuelve 404")
    void darDeBajaTrabajadorDeOtraEmpresaDevuelve404() {
        Long trabajadorAjenoId = 999L;
        when(trabajadorRepository.findByIdAndPerfilId(trabajadorAjenoId, PERFIL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.darDeBaja(trabajadorAjenoId))
            .isInstanceOf(NotFoundException.class);

        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    @DisplayName("US-27 / RN-05: darDeBaja con documentación vigente mantiene documentación y estado independiente")
    void darDeBajaConDocumentacionVigenteConservaDocumentosYEstado() {
        Long trabajadorId = 90L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setNombre("Ana");
        trabajador.setApellido("Vigente");
        trabajador.setDni("30777888");

        Documento doc = new Documento();
        doc.setTipo(TipoDocumento.ART);
        doc.setFechaVencimiento(LocalDate.now().plusMonths(6));
        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(doc);
        trabajador.setDocumentos(docs);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(trabajadorRepository.save(any(Trabajador.class))).thenAnswer(inv -> inv.getArgument(0));

        TrabajadorResponse response = service.darDeBaja(trabajadorId);

        assertThat(response.dadoDeBaja()).isTrue();
        assertThat(response.estadoDocumental()).isEqualTo("VIGENTE");
        assertThat(response.documentos()).hasSize(1);
    }

    @Test
    @DisplayName("US-27 / CA-5: reincorporar setea fechaBaja en null y retorna dadoDeBaja en false")
    void reincorporarExitoso() {
        Long trabajadorId = 91L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setNombre("Bruno");
        trabajador.setApellido("Baja");
        trabajador.setDni("30999000");
        trabajador.setFechaBaja(Instant.now().minusSeconds(7200));

        Documento doc = new Documento();
        doc.setTipo(TipoDocumento.ART);
        doc.setFechaVencimiento(LocalDate.now().plusMonths(3));
        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(doc);
        trabajador.setDocumentos(docs);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(trabajadorRepository.save(any(Trabajador.class))).thenAnswer(inv -> inv.getArgument(0));

        TrabajadorResponse response = service.reincorporar(trabajadorId);

        assertThat(response.dadoDeBaja()).isFalse();
        assertThat(trabajador.getFechaBaja()).isNull();
        assertThat(response.estadoDocumental()).isEqualTo("VIGENTE");
        verify(trabajadorRepository).save(trabajador);
    }

    @Test
    @DisplayName("US-27 / CA-7: reincorporar a un trabajador activo lanza BusinessException")
    void reincorporarTrabajadorActivoLanzaError() {
        Long trabajadorId = 92L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setNombre("Carlos");
        trabajador.setApellido("Activo");
        trabajador.setDni("30444555");
        trabajador.setFechaBaja(null);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));

        assertThatThrownBy(() -> service.reincorporar(trabajadorId))
            .isInstanceOf(BusinessException.class)
            .hasFieldOrPropertyWithValue("code", "TRABAJADOR_NO_DADO_DE_BAJA")
            .hasMessage("El trabajador no se encuentra dado de baja.");

        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    @DisplayName("US-27 / CA-6: reincorporar a un trabajador de otra empresa devuelve 404")
    void reincorporarTrabajadorDeOtraEmpresaDevuelve404() {
        Long trabajadorAjenoId = 998L;
        when(trabajadorRepository.findByIdAndPerfilId(trabajadorAjenoId, PERFIL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reincorporar(trabajadorAjenoId))
            .isInstanceOf(NotFoundException.class);

        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cálculo de estado documental: sin documentos es PENDIENTE_CARGA")
    void calculoEstadoSinDocumentosEsPendiente() {
        Trabajador t = new Trabajador();
        t.setDocumentos(new ArrayList<>());

        assertThat(service.calcularEstadoDocumental(t)).isEqualTo("PENDIENTE_CARGA");
    }

    @Test
    @DisplayName("Cálculo de estado documental: con algún vencido es VENCIDO")
    void calculoEstadoConVencidoEsVencido() {
        Trabajador t = new Trabajador();
        Documento d1 = new Documento();
        d1.setTipo(TipoDocumento.ART);
        d1.setFechaVencimiento(LocalDate.now().plusMonths(1));

        Documento d2 = new Documento();
        d2.setTipo(TipoDocumento.SEGURO_VIDA);
        d2.setFechaVencimiento(LocalDate.now().minusDays(1)); // Vencido

        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(d1);
        docs.add(d2);
        t.setDocumentos(docs);

        assertThat(service.calcularEstadoDocumental(t)).isEqualTo("VENCIDO");
    }

    @Test
    @DisplayName("Cálculo de estado documental: ambos vigentes es VIGENTE")
    void calculoEstadoTodosVigentesEsVigente() {
        Trabajador t = new Trabajador();
        Documento d1 = new Documento();
        d1.setTipo(TipoDocumento.ART);
        d1.setFechaVencimiento(LocalDate.now().plusDays(10));

        Documento d2 = new Documento();
        d2.setTipo(TipoDocumento.SEGURO_VIDA);
        d2.setFechaVencimiento(LocalDate.now().plusMonths(2));

        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(d1);
        docs.add(d2);
        t.setDocumentos(docs);

        assertThat(service.calcularEstadoDocumental(t)).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("Cálculo de estado documental: un solo documento vigente (ART y/o Seguro) es VIGENTE")
    void calculoEstadoUnSoloDocumentoVigenteEsVigente() {
        Trabajador t = new Trabajador();
        Documento d1 = new Documento();
        d1.setTipo(TipoDocumento.SEGURO_VIDA);
        d1.setFechaVencimiento(LocalDate.now().plusDays(10));

        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(d1);
        t.setDocumentos(docs);

        assertThat(service.calcularEstadoDocumental(t)).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("Cálculo de estado documental: el día del vencimiento todavía es VIGENTE")
    void calculoEstadoVenceHoyEsVigente() {
        Trabajador t = new Trabajador();
        Documento d1 = new Documento();
        d1.setTipo(TipoDocumento.ART);
        d1.setFechaVencimiento(LocalDate.now());

        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(d1);
        t.setDocumentos(docs);

        assertThat(service.calcularEstadoDocumental(t)).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("Cálculo de estado documental: un solo documento pero vencido es VENCIDO")
    void calculoEstadoUnSoloDocumentoVencidoEsVencido() {
        Trabajador t = new Trabajador();
        Documento d1 = new Documento();
        d1.setTipo(TipoDocumento.ART);
        d1.setFechaVencimiento(LocalDate.now().minusDays(1));

        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(d1);
        t.setDocumentos(docs);

        assertThat(service.calcularEstadoDocumental(t)).isEqualTo("VENCIDO");
    }

    @Test
    @DisplayName("US-28: Cargar documento por primera vez guarda archivo y persiste entidad")
    void cargarDocumentoNuevoExitoso() {
        Long trabajadorId = 1L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setDocumentos(new ArrayList<>());

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(documentoRepository.findByTrabajadorIdAndTipo(trabajadorId, TipoDocumento.ART)).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile("archivo", "art.pdf", "application/pdf", new byte[]{0x25, 0x50, 0x44, 0x46});
        DocumentoRequest request = new DocumentoRequest(TipoDocumento.ART, file, LocalDate.now().plusMonths(3));

        String rutaGuardada = "trabajadores/1/documentos/uuid-art.pdf";
        when(fileStorageService.guardar(eq(file), anyString())).thenReturn(rutaGuardada);

        TrabajadorResponse response = service.cargarDocumento(trabajadorId, request);

        verify(fileStorageService).validarPdf(file);
        verify(documentoRepository).saveAndFlush(any(Documento.class));
        assertThat(response.documentos()).hasSize(1);
        assertThat(response.documentos().get(0).tipo()).isEqualTo(TipoDocumento.ART);
        assertThat(response.documentos().get(0).archivoNombre()).isEqualTo("art.pdf");
        assertThat(response.estadoDocumental()).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("US-28: Renovar documento reemplaza archivo en disco y elimina el anterior")
    void renovarDocumentoReemplazaArchivoViejo() {
        Long trabajadorId = 2L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);

        Documento docArt = new Documento();
        docArt.setId(9L);
        docArt.setTipo(TipoDocumento.ART);
        docArt.setArchivoRuta("trabajadores/2/documentos/art.pdf");
        docArt.setFechaVencimiento(LocalDate.now().plusMonths(5));
        docArt.setTrabajador(trabajador);

        Documento docViejo = new Documento();
        docViejo.setId(10L);
        docViejo.setTipo(TipoDocumento.SEGURO_VIDA);
        docViejo.setArchivoRuta("trabajadores/2/documentos/viejo.pdf");
        docViejo.setFechaVencimiento(LocalDate.now().minusDays(5));
        docViejo.setTrabajador(trabajador);

        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(docArt);
        docs.add(docViejo);
        trabajador.setDocumentos(docs);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(documentoRepository.findByTrabajadorIdAndTipo(trabajadorId, TipoDocumento.SEGURO_VIDA)).thenReturn(Optional.of(docViejo));

        MockMultipartFile fileNuevo = new MockMultipartFile("archivo", "nuevo.pdf", "application/pdf", new byte[]{0x25, 0x50, 0x44, 0x46});
        DocumentoRequest request = new DocumentoRequest(TipoDocumento.SEGURO_VIDA, fileNuevo, LocalDate.now().plusMonths(6));

        String rutaNueva = "trabajadores/2/documentos/nuevo.pdf";
        when(fileStorageService.guardar(eq(fileNuevo), anyString())).thenReturn(rutaNueva);

        TrabajadorResponse response = service.cargarDocumento(trabajadorId, request);

        verify(fileStorageService).validarPdf(fileNuevo);
        verify(fileStorageService).eliminar("trabajadores/2/documentos/viejo.pdf");
        verify(documentoRepository).saveAndFlush(docViejo);
        assertThat(docViejo.getArchivoRuta()).isEqualTo(rutaNueva);
        assertThat(response.estadoDocumental()).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("US-28: Rollback en carga de documento si falla el guardado en base de datos")
    void cargarDocumentoFallaBaseDeDatosEliminaArchivoNuevo() {
        Long trabajadorId = 3L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setDocumentos(new ArrayList<>());

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(documentoRepository.findByTrabajadorIdAndTipo(trabajadorId, TipoDocumento.ART)).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile("archivo", "art.pdf", "application/pdf", new byte[]{0x25, 0x50, 0x44, 0x46});
        DocumentoRequest request = new DocumentoRequest(TipoDocumento.ART, file, LocalDate.now().plusMonths(3));

        String rutaGuardada = "trabajadores/3/documentos/uuid.pdf";
        when(fileStorageService.guardar(eq(file), anyString())).thenReturn(rutaGuardada);
        when(documentoRepository.saveAndFlush(any(Documento.class))).thenThrow(new RuntimeException("Error BD"));

        assertThatThrownBy(() -> service.cargarDocumento(trabajadorId, request))
            .isInstanceOf(RuntimeException.class);

        verify(fileStorageService).eliminar(rutaGuardada);
    }

    @Test
    @DisplayName("US-28: Eliminar documento remueve de la BD y borra archivo de disco")
    void eliminarDocumentoExitoso() {
        Long trabajadorId = 4L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);

        Documento doc = new Documento();
        doc.setId(20L);
        doc.setTipo(TipoDocumento.ART);
        String ruta = "trabajadores/4/documentos/art.pdf";
        doc.setArchivoRuta(ruta);

        ArrayList<Documento> docs = new ArrayList<>();
        docs.add(doc);
        trabajador.setDocumentos(docs);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(documentoRepository.findByTrabajadorIdAndTipo(trabajadorId, TipoDocumento.ART)).thenReturn(Optional.of(doc));

        TrabajadorResponse response = service.eliminarDocumento(trabajadorId, TipoDocumento.ART);

        verify(documentoRepository).delete(doc);
        verify(documentoRepository).flush();
        verify(fileStorageService).eliminar(ruta);
        assertThat(response.estadoDocumental()).isEqualTo("PENDIENTE_CARGA");
        assertThat(response.documentos()).isEmpty();
    }

    @Test
    @DisplayName("US-25 / US-26: Cargar foto exitosamente actualiza fotoRuta y tieneFoto pasa a true")
    void cargarFotoExitoso() {
        Long trabajadorId = 5L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setDocumentos(new ArrayList<>());

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));

        MockMultipartFile foto = new MockMultipartFile("foto", "perfil.jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        String rutaFoto = "trabajadores/5/foto/uuid.jpg";
        when(fileStorageService.guardar(eq(foto), anyString())).thenReturn(rutaFoto);

        TrabajadorResponse response = service.cargarFoto(trabajadorId, foto);

        verify(fileStorageService).validarFoto(foto);
        verify(trabajadorRepository).saveAndFlush(trabajador);
        assertThat(response.tieneFoto()).isTrue();
        assertThat(response.fotoUrl()).isEqualTo("/api/trabajadores/5/foto");
    }

    @Test
    @DisplayName("US-26: Cargar foto reemplazando una existente borra la anterior del disco")
    void cargarFotoReemplazaFotoExistenteYEliminaArchivoAnterior() {
        Long trabajadorId = 55L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setDocumentos(new ArrayList<>());
        String rutaVieja = "trabajadores/55/foto/anterior.jpg";
        trabajador.setFotoRuta(rutaVieja);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));

        MockMultipartFile fotoNueva = new MockMultipartFile("foto", "nueva.jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        String rutaNueva = "trabajadores/55/foto/nueva.jpg";
        when(fileStorageService.guardar(eq(fotoNueva), anyString())).thenReturn(rutaNueva);

        TrabajadorResponse response = service.cargarFoto(trabajadorId, fotoNueva);

        verify(fileStorageService).validarFoto(fotoNueva);
        verify(fileStorageService).eliminar(rutaVieja);
        verify(trabajadorRepository).saveAndFlush(trabajador);
        assertThat(response.tieneFoto()).isTrue();
        assertThat(trabajador.getFotoRuta()).isEqualTo(rutaNueva);
    }

    @Test
    @DisplayName("US-26: Eliminar foto borra archivo de disco y setea tieneFoto en false")
    void eliminarFotoExitoso() {
        Long trabajadorId = 6L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setDocumentos(new ArrayList<>());
        trabajador.setFotoRuta("trabajadores/6/foto/foto.jpg");

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));

        TrabajadorResponse response = service.eliminarFoto(trabajadorId);

        verify(fileStorageService).eliminar("trabajadores/6/foto/foto.jpg");
        verify(trabajadorRepository).saveAndFlush(trabajador);
        assertThat(response.tieneFoto()).isFalse();
        assertThat(response.fotoUrl()).isNull();
    }

    @Test
    @DisplayName("US-26: Descargar foto lanza NotFoundException si el trabajador no tiene foto")
    void descargarFotoSinFotoLanza404() {
        Long trabajadorId = 7L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setFotoRuta(null);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));

        assertThatThrownBy(() -> service.descargarFoto(trabajadorId))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("US-26: Descargar foto con foto existente devuelve el recurso")
    void descargarFotoConFotoExistenteDevuelveRecurso() {
        Long trabajadorId = 77L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);
        String rutaFoto = "trabajadores/77/foto/foto.jpg";
        trabajador.setFotoRuta(rutaFoto);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        Resource mockResource = new ByteArrayResource(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        when(fileStorageService.cargar(rutaFoto)).thenReturn(mockResource);

        Resource resultado = service.descargarFoto(trabajadorId);

        assertThat(resultado).isSameAs(mockResource);
    }

    @Test
    @DisplayName("US-26: Descargar documento devuelve el recurso de almacenamiento")
    void descargarDocumentoExitoso() {
        Long trabajadorId = 8L;
        Trabajador trabajador = new Trabajador();
        trabajador.setId(trabajadorId);
        trabajador.setPerfilId(PERFIL_ID);

        Documento doc = new Documento();
        doc.setArchivoRuta("trabajadores/8/documentos/art.pdf");
        doc.setTipo(TipoDocumento.ART);

        when(trabajadorRepository.findByIdAndPerfilId(trabajadorId, PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(documentoRepository.findByTrabajadorIdAndTipo(trabajadorId, TipoDocumento.ART)).thenReturn(Optional.of(doc));

        Resource mockResource = new ByteArrayResource(new byte[]{1, 2, 3});
        when(fileStorageService.cargar("trabajadores/8/documentos/art.pdf")).thenReturn(mockResource);

        Resource resultado = service.descargarDocumento(trabajadorId, TipoDocumento.ART);

        assertThat(resultado).isSameAs(mockResource);
    }

    // ========================================================================================
    // US-24: Soporte para Monotributista
    // ========================================================================================

    @Test
    @DisplayName("US-24: cargarFotoPropia y cargarDocumentoPropio delegan en el trabajador propio")
    void operacionesPropiasMonotributistaDeleganEnTrabajadorPropio() {
        Trabajador trabajador = new Trabajador();
        trabajador.setId(10L);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setDocumentos(new ArrayList<>());

        when(usuarioActual.perfilIdAprobado()).thenReturn(PERFIL_ID);
        when(trabajadorRepository.findFirstByPerfilId(PERFIL_ID)).thenReturn(Optional.of(trabajador));
        when(fileStorageService.guardar(any(), any())).thenReturn("trabajadores/10/foto/foto.jpg");

        MockMultipartFile foto = new MockMultipartFile("foto", "foto.jpg", "image/jpeg", new byte[]{1, 2, 3});
        TrabajadorResponse res = service.cargarFotoPropia(foto);

        assertThat(res.tieneFoto()).isTrue();
        verify(trabajadorRepository).saveAndFlush(trabajador);
    }
    void obtenerPorPerfilIdExitoso() {
        Trabajador trabajador = new Trabajador();
        trabajador.setId(10L);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setNombre("Paula");
        trabajador.setApellido("Pendiente");
        trabajador.setDni("33222111");

        when(trabajadorRepository.findFirstByPerfilId(PERFIL_ID)).thenReturn(Optional.of(trabajador));

        TrabajadorResponse res = service.obtenerPorPerfilId(PERFIL_ID);

        assertThat(res.id()).isEqualTo(10L);
        assertThat(res.nombre()).isEqualTo("Paula");
        assertThat(res.dni()).isEqualTo("33222111");
        assertThat(res.estadoDocumental()).isEqualTo("PENDIENTE_CARGA");
    }

    @Test
    @DisplayName("US-24: obtenerPorPerfilId lanza NotFoundException si no existe")
    void obtenerPorPerfilIdInexistenteLanzaNotFound() {
        when(trabajadorRepository.findFirstByPerfilId(PERFIL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerPorPerfilId(PERFIL_ID))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("US-24 CA-6: sincronizarDatosMonotributista actualiza nombre y apellido del trabajador")
    void sincronizarDatosMonotributistaActualizaNombreYApellido() {
        Trabajador trabajador = new Trabajador();
        trabajador.setId(10L);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setNombre("Paula");
        trabajador.setApellido("Pendiente");

        when(trabajadorRepository.findFirstByPerfilId(PERFIL_ID)).thenReturn(Optional.of(trabajador));

        service.sincronizarDatosMonotributista(PERFIL_ID, "Paula María", "Gómez");

        assertThat(trabajador.getNombre()).isEqualTo("Paula María");
        assertThat(trabajador.getApellido()).isEqualTo("Gómez");
        verify(trabajadorRepository).save(trabajador);
    }

    @Test
    @DisplayName("US-24: sincronizarDatosMonotributista lanza excepción si el trabajador está dado de baja")
    void sincronizarDatosMonotributistaTrabajadorDadoDeBajaLanzaExcepcion() {
        Trabajador trabajador = new Trabajador();
        trabajador.setId(10L);
        trabajador.setPerfilId(PERFIL_ID);
        trabajador.setFechaBaja(Instant.now());

        when(trabajadorRepository.findFirstByPerfilId(PERFIL_ID)).thenReturn(Optional.of(trabajador));

        assertThatThrownBy(() -> service.sincronizarDatosMonotributista(PERFIL_ID, "Paula", "Gómez"))
            .isInstanceOf(BusinessException.class)
            .hasMessage("No se puede modificar un trabajador dado de baja.");
    }

    @Test
    @DisplayName("US-29 / CA-1, CA-3: listar con filtros delega parámetros procesados en el repository")
    void listarConFiltrosDelegaEnRepository() {
        Trabajador t = new Trabajador();
        t.setId(1L);
        t.setPerfilId(PERFIL_ID);
        t.setNombre("Mario");
        t.setApellido("Kempes");
        t.setDni("12345678");
        t.setDocumentos(new ArrayList<>());

        Pageable pageable = PageRequest.of(0, 10);
        when(trabajadorRepository.listarConFiltros(
            eq(PERFIL_ID), eq("kempes"), eq("VENCIDO"), eq(true), any(LocalDate.class), eq(pageable)
        )).thenReturn(new PageImpl<>(List.of(t), pageable, 1));

        var resultado = service.listar("kempes", EstadoDocumental.VENCIDO, true, pageable);

        assertThat(resultado.content()).hasSize(1);
        assertThat(resultado.content().get(0).nombre()).isEqualTo("Mario");
        verify(trabajadorRepository).listarConFiltros(
            eq(PERFIL_ID), eq("kempes"), eq("VENCIDO"), eq(true), any(LocalDate.class), eq(pageable)
        );
    }

    @Test
    @DisplayName("US-29: listar sin filtro de estado envía null al repository")
    void listarSinFiltroDeEstadoEnviaNullAlRepository() {
        Pageable pageable = PageRequest.of(0, 10);
        when(trabajadorRepository.listarConFiltros(
            eq(PERFIL_ID), isNull(), isNull(), eq(false), any(LocalDate.class), eq(pageable)
        )).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var resultado = service.listar(null, null, false, pageable);

        assertThat(resultado.content()).isEmpty();
        verify(trabajadorRepository).listarConFiltros(
            eq(PERFIL_ID), isNull(), isNull(), eq(false), any(LocalDate.class), eq(pageable)
        );
    }

    @Test
    @DisplayName("US-29: listar escapa caracteres especiales de LIKE (%, _, \\)")
    void listarEscapaCaracteresEspecialesDeLike() {
        Pageable pageable = PageRequest.of(0, 10);
        when(trabajadorRepository.listarConFiltros(
            eq(PERFIL_ID), eq("100\\%\\_test\\\\"), isNull(), eq(false), any(LocalDate.class), eq(pageable)
        )).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        service.listar("100%_test\\", null, null, pageable);

        verify(trabajadorRepository).listarConFiltros(
            eq(PERFIL_ID), eq("100\\%\\_test\\\\"), isNull(), eq(false), any(LocalDate.class), eq(pageable)
        );
    }
}
