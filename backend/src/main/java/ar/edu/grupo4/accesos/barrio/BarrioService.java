package ar.edu.grupo4.accesos.barrio;

import ar.edu.grupo4.accesos.common.validacion.FormatoNombre;
import ar.edu.grupo4.accesos.barrio.dto.AsignarOperadorRequest;
import ar.edu.grupo4.accesos.barrio.dto.BarrioRequest;
import ar.edu.grupo4.accesos.common.exception.BusinessException;
import ar.edu.grupo4.accesos.common.exception.NotFoundException;
import ar.edu.grupo4.accesos.movimiento.MovimientoService;
import ar.edu.grupo4.accesos.ubicacion.Localidad;
import ar.edu.grupo4.accesos.ubicacion.UbicacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class BarrioService {

    static final String OPERADOR_OCUPADO = "El Operador ya está asignado a otro barrio";
    static final String MOTIVO_EGRESO_DESACTIVACION = "Egreso automático por desactivación del barrio";
    static final String BARRIO_DUPLICADO = "Ya existe un barrio con ese nombre en esa localidad";

    private final BarrioRepository barrioRepository;
    private final OperadorService operadorService;
    private final UbicacionService ubicacionService;
    private final MovimientoService movimientoService;

    /** US-10: el barrio nace Inactivo y sin Operador (RN-10). No puede repetirse el nombre en la misma localidad. */
    @Transactional
    public Barrio crear(BarrioRequest request) {
        String nombre = FormatoNombre.normalizar(request.nombre());
        Localidad localidad = ubicacionService.obtenerLocalidad(request.localidadId());
        if (barrioRepository.existsByNombreIgnoreCaseAndLocalidadId(nombre, localidad.getId())) {
            throw barrioDuplicado();
        }
        Barrio creado = guardar(new Barrio(nombre, localidad, request.direccion().trim()));
        log.info("Barrio {} creado", creado.getId());
        return creado;
    }

    /**
     * US-10 y US-45: listado paginado (RNF-08), en orden alfabético por nombre (y por id, para que dos barrios con el
     * mismo nombre en distintas localidades no cambien de página entre una consulta y otra). Sin filtro, todos.
     */
    @Transactional(readOnly = true)
    public Page<Barrio> listar(FiltroBarrio filtro, Pageable pageable) {
        EstadoBarrio estado = null;
        if (filtro == FiltroBarrio.ACTIVO) {
            estado = EstadoBarrio.ACTIVO;
        } else if (filtro == FiltroBarrio.INACTIVO) {
            estado = EstadoBarrio.INACTIVO;
        }
        Pageable ordenado = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("nombre", "id"));
        return barrioRepository.listarConFiltro(estado, filtro == FiltroBarrio.SIN_OPERADOR, ordenado);
    }

    /**
     * US-30: barrios activos dentro de los ids dados, paginados y ordenados alfabéticamente (RNF-08).
     * Evita consultar la base si la colección llega vacía.
     */
    @Transactional(readOnly = true)
    public Page<Barrio> listarActivosPorIds(Collection<Long> ids, Pageable pageable) {
        if (ids == null || ids.isEmpty()) {
            return Page.empty(pageable);
        }
        Pageable ordenado = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("nombre", "id"));
        return barrioRepository.findByIdInAndEstado(ids, EstadoBarrio.ACTIVO, ordenado);
    }

    /** US-11: datos de un barrio para precargar el formulario de edición. */
    @Transactional(readOnly = true)
    public Barrio obtener(Long id) {
        return barrioRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("El barrio no existe."));
    }

    /** Operadores a cargo de los barrios dados, por id de Operador (una sola consulta; los barrios sin Operador no aportan). */
    @Transactional(readOnly = true)
    public Map<Long, Operador> operadoresDe(Collection<Barrio> barrios) {
        List<Long> ids = barrios.stream().map(Barrio::getOperadorId).filter(Objects::nonNull).distinct().toList();
        return ids.isEmpty() ? new HashMap<>() : operadorService.buscarPorIds(ids);
    }

    /**
     * US-11: modifica nombre, localidad (T-11) y dirección. No toca el estado ni el Operador
     * (el Operador se asigna por US-45 y se reemplaza por US-14; el estado, por US-12).
     */
    @Transactional
    public Barrio modificar(Long id, BarrioRequest request) {
        Barrio barrio = obtener(id);
        String nombre = FormatoNombre.normalizar(request.nombre());
        Localidad localidad = ubicacionService.obtenerLocalidad(request.localidadId());
        if (barrioRepository.existsByNombreIgnoreCaseAndLocalidadIdAndIdNot(nombre, localidad.getId(), id)) {
            throw barrioDuplicado();
        }
        barrio.setNombre(nombre);
        barrio.setLocalidad(localidad);
        barrio.setDireccion(request.direccion().trim());
        Barrio modificado = guardar(barrio);
        log.info("Barrio {} modificado", id);
        return modificado;
    }

    /** Guarda y fuerza el INSERT/UPDATE: si dos pedidos iguales llegan a la vez, el índice único de la base frena al segundo. */
    private Barrio guardar(Barrio barrio) {
        try {
            return barrioRepository.saveAndFlush(barrio);
        } catch (DataIntegrityViolationException e) {
            throw barrioDuplicado();
        }
    }

    private static BusinessException barrioDuplicado() {
        return new BusinessException("BARRIO_DUPLICADO", BARRIO_DUPLICADO);
    }

    /**
     * US-12: activa o desactiva el barrio (baja lógica y reversible, RN-13): no se borra nada. Solo se activa un barrio
     * con Operador (RN-10). Al desactivar, el Operador sigue asignado y se registra un egreso automático por cada
     * ingreso abierto, todo en una transacción. Pedir el estado que el barrio ya tiene no cambia nada.
     * Sus Guardias dejan de poder iniciar sesión y operar, y la garita responde "barrio inactivo", sin tocar ese
     * código: lo resuelven el login, el filtro de sesión y verificar_acceso leyendo el estado del barrio.
     */
    @Transactional
    public Barrio cambiarEstado(Long id, boolean activo) {
        // Bloqueado, así dos Administradores no lo cambian a la vez
        Barrio barrio = barrioRepository.findByIdForUpdate(id)
            .orElseThrow(() -> new NotFoundException("El barrio no existe."));
        EstadoBarrio nuevo = activo ? EstadoBarrio.ACTIVO : EstadoBarrio.INACTIVO;
        if (barrio.getEstado() == nuevo) {
            return barrio;
        }
        if (activo && barrio.getOperadorId() == null) {
            throw new BusinessException("BARRIO_SIN_OPERADOR", "Debe asignar un Operador antes de activar el barrio");
        }
        barrio.setEstado(nuevo);
        Barrio guardado = barrioRepository.saveAndFlush(barrio);
        if (activo) {
            log.info("Barrio {} activado", id);
        } else {
            int egresos = movimientoService.registrarEgresosAutomaticos(id, MOTIVO_EGRESO_DESACTIVACION);
            log.info("Barrio {} desactivado: {} egresos automáticos", id, egresos);
        }
        return guardado;
    }

    /**
     * US-45: asigna un Operador a un barrio sin Operador y lo deja Activo (RF-34, RN-10), todo en una transacción.
     * El Operador puede ser uno disponible o uno nuevo, que se crea en la misma operación (si algo falla, no queda
     * creado). Si otro Administrador lo asignó mientras tanto, no se asigna y se informa.
     */
    @Transactional
    public Barrio asignarOperador(Long barrioId, AsignarOperadorRequest request) {
        exigirUnSoloOperador(request);

        Barrio barrio = barrioRepository.findByIdForUpdate(barrioId)
            .orElseThrow(() -> new NotFoundException("El barrio no existe."));
        if (barrio.getOperadorId() != null) {
            throw new BusinessException("BARRIO_CON_OPERADOR",
                "El barrio ya tiene un Operador asignado. Para cambiarlo, reemplazalo.");
        }

        Long operadorId = operadorParaAsignar(request);
        barrio.setOperadorId(operadorId);
        barrio.setEstado(EstadoBarrio.ACTIVO);
        Barrio asignado = guardarConOperador(barrio);
        log.info("Operador {} asignado al barrio {}", operadorId, barrioId);
        return asignado;
    }

    /**
     * US-14: reemplaza al Operador de un barrio (RF-03, RN-10), todo en una transacción: el anterior queda sin barrio
     * (su cuenta sigue y vuelve a figurar Disponible) y el nuevo, uno disponible o uno creado en este mismo pedido,
     * queda asignado. Nunca existe un momento con el barrio sin Operador ni con dos: es un solo cambio de operador_id
     * sobre el barrio bloqueado. Si cualquier paso falla (el Operador nuevo no se puede crear, otro Administrador lo
     * tomó antes, error de la base), no se modifica nada y el anterior sigue asignado. Vale para un barrio Activo o
     * Inactivo y no cambia su estado. Al anterior se le cierran las sesiones: sin barrio no puede operar (RN-15).
     */
    @Transactional
    public Barrio reemplazarOperador(Long barrioId, AsignarOperadorRequest request) {
        exigirUnSoloOperador(request);

        Barrio barrio = barrioRepository.findByIdForUpdate(barrioId)
            .orElseThrow(() -> new NotFoundException("El barrio no existe."));
        Long anterior = barrio.getOperadorId();
        if (anterior == null) {
            throw new BusinessException("BARRIO_SIN_OPERADOR_ACTUAL",
                "El barrio no tiene Operador. Asignale uno en lugar de reemplazarlo.");
        }
        if (anterior.equals(request.operadorId())) {
            throw new BusinessException("OPERADOR_YA_ASIGNADO", "Ese Operador ya está asignado a este barrio");
        }

        Long nuevo = operadorParaAsignar(request);
        barrio.setOperadorId(nuevo);
        Barrio reemplazado = guardarConOperador(barrio);
        operadorService.cerrarSesiones(anterior);
        log.info("Operador {} reemplazado por {} en el barrio {}", anterior, nuevo, barrioId);
        return reemplazado;
    }

    // Exactamente uno: un Operador existente (operadorId) o uno nuevo (nuevoOperador)
    private void exigirUnSoloOperador(AsignarOperadorRequest request) {
        boolean conOperadorExistente = request.operadorId() != null;
        boolean conOperadorNuevo = request.nuevoOperador() != null;
        if (!conOperadorExistente && !conOperadorNuevo) {
            throw new BusinessException("OPERADOR_REQUERIDO", "Debe seleccionar un Operador");
        }
        if (conOperadorExistente && conOperadorNuevo) {
            throw new BusinessException("OPERADOR_AMBIGUO", "Indicá un Operador existente o uno nuevo, no ambos.");
        }
    }

    // El Operador que queda a cargo: uno existente (que debe estar disponible) o uno que se crea en esta transacción
    private Long operadorParaAsignar(AsignarOperadorRequest request) {
        if (request.nuevoOperador() != null) {
            return operadorService.crear(request.nuevoOperador()).id();
        }
        Long operadorId = request.operadorId();
        if (!operadorService.existe(operadorId)) {
            throw new NotFoundException("El Operador no existe.");
        }
        if (barrioRepository.existsByOperadorId(operadorId)) {
            throw new BusinessException("OPERADOR_OCUPADO", OPERADOR_OCUPADO);
        }
        return operadorId;
    }

    private Barrio guardarConOperador(Barrio barrio) {
        try {
            return barrioRepository.saveAndFlush(barrio);
        } catch (DataIntegrityViolationException e) {
            // Otro Administrador asignó ese Operador entre la verificación y el guardado (la base lo impide: UNIQUE)
            throw new BusinessException("OPERADOR_OCUPADO", OPERADOR_OCUPADO);
        }
    }
}
