package ar.edu.grupo4.accesos.reporte;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-22 (RI-04): informe general de la plataforma. Las tres consultas van en una misma transacción de solo lectura
 * con aislamiento REPEATABLE READ, para que los números salgan de la misma foto de la base. Con el aislamiento por
 * defecto de PostgreSQL (READ COMMITTED) cada consulta ve los cambios confirmados hasta ese momento, y un alta entre
 * una consulta y la siguiente podría dejar totales que no cierran entre sí.
 */
@Service
@RequiredArgsConstructor
public class InformeGeneralService {

    private final InformeGeneralRepository repository;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public InformeGeneralResponse obtener() {
        return new InformeGeneralResponse(
            repository.contarBarrios(),
            repository.contarPerfiles(),
            repository.contarOperadores());
    }
}
