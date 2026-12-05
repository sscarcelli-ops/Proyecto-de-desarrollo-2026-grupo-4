package ar.edu.grupo4.accesos.perfil;

import ar.edu.grupo4.accesos.common.validacion.FormatoNombre;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.text.Normalizer;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class PerfilService {

    private static final Pattern PATTERN_CUIT_CUIL = Pattern.compile("^\\d{2}-?\\d{8}-?\\d$");
    private static final Pattern PATTERN_DNI = Pattern.compile("^\\d{7,8}$");

    private final PerfilRepository perfilRepository;
    private final UsuarioService usuarioService;
    private final FileStorageService fileStorageService;
    private final TrabajadorService trabajadorService;
    private final MovimientoService movimientoService;

    /** US-21: motivo de los egresos que se registran solos al suspender (RF-06). */
    static final String MOTIVO_EGRESO_SUSPENSION = "Egreso automático por suspensión de Empresa o Monotributista";

    /**
     * US-03: Solicita perfil de Empresa o Monotributista para el usuario autenticado.
     */
    @Transactional
    public PerfilResponse solicitar(Long usuarioId, SolicitarPerfilRequest request) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId)
            .orElseThrow(NotFoundException::new);

        // Bloqueo multirol: quien ya tiene roles no puede solicitar perfil (Admin, Operador, Guardia, etc.)
        if (!usuario.getRoles().isEmpty()) {
            throw new BusinessException("USUARIO_CON_ROL",
                "Los usuarios con rol asignado no pueden solicitar un perfil", HttpStatus.FORBIDDEN);
        }

        if (perfilRepository.existsByUsuarioId(usuarioId)) {
            throw new BusinessException("SOLICITUD_DUPLICADA",
                "Ya posees una solicitud de perfil registrada");
        }

        validarArchivoConstancia(request.constancia());

        Perfil perfil;
        if (request.tipo() == TipoPerfil.EMPRESA) {
            perfil = procesarEmpresa(usuario, request);
        } else if (request.tipo() == TipoPerfil.MONOTRIBUTISTA) {
            perfil = procesarMonotributista(usuario, request);
        } else {
            throw new BusinessException("TIPO_INVALIDO", "Tipo de perfil inválido", HttpStatus.BAD_REQUEST);
        }

        // Subir constancia a disco (perfiles/{usuarioId}/constancia)
        String subdirectorio = "perfiles/" + usuarioId + "/constancia";
        String rutaArchivo = fileStorageService.guardar(request.constancia(), subdirectorio);
        perfil.setConstanciaRuta(rutaArchivo);

        if (request.telefono() != null && !request.telefono().isBlank()) {
            perfil.setTelefono(request.telefono().trim());
        }

        // saveAndFlush: si la base rechaza el insert (ej. CUIT cargado a la vez por otra cuenta), el error sale acá
        // y se borra la constancia para no dejar archivos sin solicitud
        try {
            Perfil guardado = perfilRepository.saveAndFlush(perfil);
            return PerfilResponse.from(guardado);
        } catch (RuntimeException e) {
            fileStorageService.eliminar(rutaArchivo);
            throw e;
        }
    }

    /**
     * US-09: corrige y reenvía una solicitud rechazada (RF-33). Mismas validaciones que US-03; el tipo (Empresa o
     * Monotributista) no cambia. La constancia es opcional: si no se sube otra, queda la que estaba. Vuelve a
     * "Pendiente de aprobación" y se borra el motivo del rechazo anterior.
     */
    @Transactional
    public PerfilResponse reenviar(Long usuarioId, SolicitarPerfilRequest request) {
        Perfil perfil = perfilRepository.findByUsuarioId(usuarioId)
            .orElseThrow(NotFoundException::new);

        if (perfil.getEstado() != EstadoPerfil.RECHAZADO) {
            throw new BusinessException("ESTADO_INVALIDO", "Solo se puede corregir y reenviar una solicitud rechazada");
        }
        if (request.tipo() != perfil.getTipo()) {
            throw new BusinessException("TIPO_INVALIDO",
                "No se puede cambiar el tipo de perfil de la solicitud", HttpStatus.BAD_REQUEST);
        }

        if (perfil.getTipo() == TipoPerfil.EMPRESA) {
            completarEmpresa(perfil, request, perfil.getId());
        } else {
            completarMonotributista(perfil, request, perfil.getId());
        }
        // Al corregir se puede borrar el teléfono (es opcional)
        perfil.setTelefono(request.telefono() != null && !request.telefono().isBlank()
            ? request.telefono().trim()
            : null);

        // Constancia nueva solo si se subió otra. La anterior se borra recién cuando la corrección quedó guardada
        String constanciaAnterior = null;
        String constanciaNueva = null;
        if (request.constancia() != null && !request.constancia().isEmpty()) {
            fileStorageService.validarPdf(request.constancia());
            constanciaNueva = fileStorageService.guardar(request.constancia(), "perfiles/" + usuarioId + "/constancia");
            constanciaAnterior = perfil.getConstanciaRuta();
            perfil.setConstanciaRuta(constanciaNueva);
        }

        perfil.setEstado(EstadoPerfil.PENDIENTE);
        perfil.setMotivoRechazo(null);
        perfil.setResueltoEn(null);

        Perfil guardado;
        try {
            guardado = perfilRepository.saveAndFlush(perfil);
        } catch (RuntimeException e) {
            if (constanciaNueva != null) {
                fileStorageService.eliminar(constanciaNueva);
            }
            throw e;
        }
        if (constanciaAnterior != null) {
            borrarAlConfirmar(constanciaAnterior);
        }
        log.info("Perfil {} ({}) corregido y reenviado", perfil.getId(), perfil.getTipo());
        return PerfilResponse.from(guardado);
    }

    /** Borra el archivo cuando la transacción se confirma: si algo falla después, la constancia anterior sigue. */
    private void borrarAlConfirmar(String ruta) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            fileStorageService.eliminar(ruta);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                fileStorageService.eliminar(ruta);
            }
        });
    }

    /**
     * Consulta el perfil del usuario autenticado (para redirección o vista de estado).
     */
    @Transactional(readOnly = true)
    public PerfilResponse obtenerPorUsuarioId(Long usuarioId) {
        return perfilRepository.findByUsuarioId(usuarioId)
            .map(PerfilResponse::from)
            .orElseThrow(NotFoundException::new);
    }

    /**
     * US-18: Listado paginado de Empresas y Monotributistas para el Administrador.
     */
    @Transactional(readOnly = true)
    public PageResponse<PerfilResponse> listar(EstadoPerfil estado, String q, Pageable pageable) {
        String filtroTexto = (q != null && !q.isBlank()) ? escaparLike(sinTildes(q.trim())) : null;
        Page<Perfil> pagina = perfilRepository.listarConFiltros(estado, filtroTexto, pageable);
        return PageResponse.from(pagina.map(PerfilResponse::from));
    }

    private String escaparLike(String texto) {
        return texto
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
    }

    // Minúsculas y sin tildes, igual que el TRANSLATE de la consulta: "Álvarez" -> "alvarez", "Núñez" -> "nunez"
    private String sinTildes(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    /**
     * US-18: Detalle de un perfil por ID para el Administrador.
     */
    @Transactional(readOnly = true)
    public PerfilResponse obtenerPorId(Long id) {
        return perfilRepository.findById(id)
            .map(PerfilResponse::from)
            .orElseThrow(NotFoundException::new);
    }

    /**
     * US-18: Carga el archivo de constancia de inscripción en PDF para su visualización o descarga.
     */
    @Transactional(readOnly = true)
    public Resource obtenerConstancia(Long id) {
        Perfil perfil = perfilRepository.findById(id)
            .orElseThrow(NotFoundException::new);
        return fileStorageService.cargar(perfil.getConstanciaRuta());
    }

    /**
     * US-20: Aprueba la solicitud de perfil, actualiza el estado a APROBADO, asigna
     * el rol EMPRESA o MONOTRIBUTISTA al usuario a través de UsuarioService y cierra
     * las sesiones activas para obligar a refrescar el token con el nuevo rol.
     */
    @Transactional
    public PerfilResponse aprobar(Long id) {
        Perfil perfil = perfilRepository.findById(id)
            .orElseThrow(NotFoundException::new);

        if (perfil.getEstado() != EstadoPerfil.PENDIENTE) {
            throw new BusinessException("ESTADO_INVALIDO",
                "Solo se pueden aprobar solicitudes en estado pendiente", HttpStatus.BAD_REQUEST);
        }

        String codigoRol = (perfil.getTipo() == TipoPerfil.EMPRESA) ? "EMPRESA" : "MONOTRIBUTISTA";
        Usuario usuario = perfil.getUsuario();

        usuarioService.asignarRol(usuario.getId(), codigoRol);
        usuarioService.cerrarSesiones(usuario.getId());

        perfil.setEstado(EstadoPerfil.APROBADO);
        perfil.setMotivoRechazo(null);
        perfil.setResueltoEn(OffsetDateTime.now());

        Perfil guardado = perfilRepository.save(perfil);
        log.info("Perfil {} ({}) aprobado para el usuario {}", id, perfil.getTipo(), usuario.getId());

        // US-23: Si es Monotributista, vincularlo automáticamente como su propio y único trabajador (RF-09, RN-07)
        if (perfil.getTipo() == TipoPerfil.MONOTRIBUTISTA) {
            trabajadorService.registrarMonotributista(
                guardado.getId(),
                guardado.getNombre(),
                guardado.getApellido(),
                guardado.getDniTitular()
            );
        }

        return PerfilResponse.from(guardado);
    }

    /**
     * US-20: Rechaza la solicitud de perfil requiriendo obligatoriamente un motivo.
     */
    @Transactional
    public PerfilResponse rechazar(Long id, RechazarPerfilRequest request) {
        if (request == null || request.motivo() == null || request.motivo().trim().isBlank()) {
            throw new BusinessException("CAMPO_OBLIGATORIO",
                "El motivo de rechazo es obligatorio", HttpStatus.BAD_REQUEST);
        }

        Perfil perfil = perfilRepository.findById(id)
            .orElseThrow(NotFoundException::new);

        if (perfil.getEstado() != EstadoPerfil.PENDIENTE) {
            throw new BusinessException("ESTADO_INVALIDO",
                "Solo se pueden rechazar solicitudes en estado pendiente", HttpStatus.BAD_REQUEST);
        }

        perfil.setEstado(EstadoPerfil.RECHAZADO);
        perfil.setMotivoRechazo(request.motivo().trim());
        perfil.setResueltoEn(OffsetDateTime.now());

        Perfil guardado = perfilRepository.save(perfil);
        // T-10: sin el motivo, que es texto libre y puede tener datos personales (queda guardado en el perfil)
        log.info("Perfil {} ({}) rechazado", id, perfil.getTipo());
        return PerfilResponse.from(guardado);
    }

    /**
     * US-21: suspende una Empresa o Monotributista aprobado, con un motivo opcional (RF-06). En la misma transacción
     * registra el egreso automático de sus trabajadores que estaban adentro de algún barrio.
     * No se borra nada: el rol, las habilitaciones por barrio, los trabajadores y el historial quedan como estaban.
     * Lo que impide operar es el estado: el login, el filtro de cada petición (con el token vigente) y la garita
     * leen perfil.estado y responden "suspendida" sin tocar ese código.
     */
    @Transactional
    public PerfilResponse suspender(Long id, SuspenderPerfilRequest request) {
        // Bloqueado: si otro Administrador lo está suspendiendo o reactivando, espera y ve el estado nuevo
        Perfil perfil = perfilRepository.findByIdForUpdate(id)
            .orElseThrow(NotFoundException::new);

        if (perfil.getEstado() != EstadoPerfil.APROBADO) {
            throw new BusinessException("ESTADO_INVALIDO", "Solo se puede suspender una Empresa o Monotributista aprobado");
        }

        String motivo = request != null && request.motivo() != null && !request.motivo().isBlank()
            ? request.motivo().trim()
            : null;
        perfil.setEstado(EstadoPerfil.SUSPENDIDO);
        perfil.setMotivoSuspension(motivo);
        Perfil guardado = perfilRepository.saveAndFlush(perfil);

        int egresos = movimientoService.registrarEgresosAutomaticosDePerfil(id, MOTIVO_EGRESO_SUSPENSION);
        // T-10: sin el motivo, que es texto libre
        log.info("Perfil {} ({}) suspendido: {} egresos automáticos", id, perfil.getTipo(), egresos);
        return PerfilResponse.from(guardado);
    }

    /**
     * US-21: reactiva una Empresa o Monotributista suspendido. Vuelve a Aprobado con las mismas habilitaciones por
     * barrio que tenía (nunca se borraron) y con todo su historial (RF-06).
     */
    @Transactional
    public PerfilResponse reactivar(Long id) {
        Perfil perfil = perfilRepository.findByIdForUpdate(id)
            .orElseThrow(NotFoundException::new);

        if (perfil.getEstado() != EstadoPerfil.SUSPENDIDO) {
            throw new BusinessException("ESTADO_INVALIDO", "Solo se puede reactivar una Empresa o Monotributista suspendido");
        }

        perfil.setEstado(EstadoPerfil.APROBADO);
        perfil.setMotivoSuspension(null);
        Perfil guardado = perfilRepository.save(perfil);
        log.info("Perfil {} ({}) reactivado", id, perfil.getTipo());
        return PerfilResponse.from(guardado);
    }

    private Perfil procesarEmpresa(Usuario usuario, SolicitarPerfilRequest request) {
        Perfil p = new Perfil();
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.EMPRESA);
        p.setEstado(EstadoPerfil.PENDIENTE);
        completarEmpresa(p, request, null);
        return p;
    }

    private Perfil procesarMonotributista(Usuario usuario, SolicitarPerfilRequest request) {
        Perfil p = new Perfil();
        p.setUsuario(usuario);
        p.setTipo(TipoPerfil.MONOTRIBUTISTA);
        p.setEstado(EstadoPerfil.PENDIENTE);
        completarMonotributista(p, request, null);
        return p;
    }

    /**
     * Valida y carga los datos fiscales de una Empresa (US-03; también al corregir, US-09).
     * idPropio: la solicitud que se corrige, para no contar su propio CUIT como repetido; null en una nueva.
     */
    private void completarEmpresa(Perfil p, SolicitarPerfilRequest request, Long idPropio) {
        if (request.cuit() == null || request.cuit().isBlank()) {
            throw new BusinessException("CAMPO_OBLIGATORIO", "El CUIT es obligatorio", HttpStatus.BAD_REQUEST);
        }
        String cuit = normalizarCuitCuil(request.cuit());
        if (!PATTERN_CUIT_CUIL.matcher(request.cuit().trim()).matches()) {
            throw new BusinessException("FORMATO_INVALIDO", "Formato de CUIT no válido", HttpStatus.BAD_REQUEST);
        }
        boolean repetido = idPropio == null
            ? perfilRepository.existsByCuitCuil(cuit)
            : perfilRepository.existsByCuitCuilAndIdNot(cuit, idPropio);
        if (repetido) {
            throw new BusinessException("CUIT_DUPLICADO", "Este CUIT ya se encuentra registrado");
        }

        if (request.razonSocial() == null || request.razonSocial().isBlank()) {
            throw new BusinessException("CAMPO_OBLIGATORIO", "La razón social es obligatoria", HttpStatus.BAD_REQUEST);
        }

        p.setCuitCuil(cuit);
        p.setRazonSocial(FormatoNombre.normalizar(request.razonSocial()));
    }

    /**
     * Valida y carga los datos de un Monotributista (US-03; también al corregir, US-09).
     * idPropio: la solicitud que se corrige, para no contar su propio CUIL o DNI como repetido; null en una nueva.
     */
    private void completarMonotributista(Perfil p, SolicitarPerfilRequest request, Long idPropio) {
        if (request.cuil() == null || request.cuil().isBlank()) {
            throw new BusinessException("CAMPO_OBLIGATORIO", "El CUIL es obligatorio", HttpStatus.BAD_REQUEST);
        }
        String cuil = normalizarCuitCuil(request.cuil());
        if (!PATTERN_CUIT_CUIL.matcher(request.cuil().trim()).matches()) {
            throw new BusinessException("FORMATO_INVALIDO", "Formato de CUIL no válido", HttpStatus.BAD_REQUEST);
        }
        boolean cuilRepetido = idPropio == null
            ? perfilRepository.existsByCuitCuil(cuil)
            : perfilRepository.existsByCuitCuilAndIdNot(cuil, idPropio);
        if (cuilRepetido) {
            throw new BusinessException("CUIL_DUPLICADO", "Este CUIL ya se encuentra registrado");
        }

        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new BusinessException("CAMPO_OBLIGATORIO", "El nombre es obligatorio", HttpStatus.BAD_REQUEST);
        }
        if (request.apellido() == null || request.apellido().isBlank()) {
            throw new BusinessException("CAMPO_OBLIGATORIO", "El apellido es obligatorio", HttpStatus.BAD_REQUEST);
        }
        if (request.dni() == null || request.dni().isBlank()) {
            throw new BusinessException("CAMPO_OBLIGATORIO", "El DNI es obligatorio", HttpStatus.BAD_REQUEST);
        }

        String dni = request.dni().trim();
        if (!PATTERN_DNI.matcher(dni).matches()) {
            throw new BusinessException("FORMATO_INVALIDO", "Formato de DNI no válido", HttpStatus.BAD_REQUEST);
        }

        boolean dniRepetido = idPropio == null
            ? perfilRepository.existsByDniTitularAndTipo(dni, TipoPerfil.MONOTRIBUTISTA)
            : perfilRepository.existsByDniTitularAndTipoAndIdNot(dni, TipoPerfil.MONOTRIBUTISTA, idPropio);
        if (dniRepetido) {
            throw new BusinessException("DNI_DUPLICADO", "Este DNI ya está asociado a un Monotributista");
        }

        p.setCuitCuil(cuil);
        p.setNombre(FormatoNombre.normalizar(request.nombre()));
        p.setApellido(FormatoNombre.normalizar(request.apellido()));
        p.setDniTitular(dni);
    }

    // ========================================================================================
    // US-24: Completar el perfil propio del Monotributista
    // ========================================================================================

    /**
     * Obtiene el perfil propio del Monotributista y los datos de su trabajador vinculado (US-24).
     */
    @Transactional(readOnly = true)
    public MonotributistaPerfilResponse obtenerPerfilMonotributista(Long perfilId) {
        Perfil perfil = perfilRepository.findById(perfilId)
            .orElseThrow(NotFoundException::new);

        if (perfil.getTipo() != TipoPerfil.MONOTRIBUTISTA) {
            throw new BusinessException("PERFIL_INVALIDO",
                "El perfil no corresponde a un Monotributista", HttpStatus.FORBIDDEN);
        }

        TrabajadorResponse trabajador = trabajadorService.obtenerPorPerfilId(perfilId);
        return MonotributistaPerfilResponse.from(perfil, trabajador);
    }

    /**
     * Modifica nombre y apellido del Monotributista (US-24, CA-6).
     * Sincroniza atómicamente el nombre y apellido en la tabla trabajador.
     * DNI y CUIL son inmutables.
     */
    @Transactional
    public MonotributistaPerfilResponse modificarPerfilMonotributista(Long perfilId, MonotributistaPerfilModificarRequest request) {
        Perfil perfil = perfilRepository.findById(perfilId)
            .orElseThrow(NotFoundException::new);

        if (perfil.getTipo() != TipoPerfil.MONOTRIBUTISTA) {
            throw new BusinessException("PERFIL_INVALIDO",
                "El perfil no corresponde a un Monotributista", HttpStatus.FORBIDDEN);
        }

        perfil.setNombre(FormatoNombre.normalizar(request.nombre()));
        perfil.setApellido(FormatoNombre.normalizar(request.apellido()));
        perfilRepository.save(perfil);
        log.info("Perfil Monotributista {} actualizado", perfilId);

        trabajadorService.sincronizarDatosMonotributista(perfilId, request.nombre(), request.apellido());

        TrabajadorResponse trabajador = trabajadorService.obtenerPorPerfilId(perfilId);
        return MonotributistaPerfilResponse.from(perfil, trabajador);
    }

    private void validarArchivoConstancia(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("CONSTANCIA_OBLIGATORIA", "Debe adjuntar la constancia de inscripción", HttpStatus.BAD_REQUEST);
        }

        // Tipo real (%PDF) y tamaño: validación común de T-05, la misma que usan los documentos de US-28
        fileStorageService.validarPdf(archivo);
    }

    private String normalizarCuitCuil(String valor) {
        String limpio = valor.replaceAll("[^0-9]", "");
        if (limpio.length() == 11) {
            return limpio.substring(0, 2) + "-" + limpio.substring(2, 10) + "-" + limpio.substring(10);
        }
        return valor.trim();
    }
}
