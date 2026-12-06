package ar.edu.grupo4.accesos.reporte;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-22 (RI-04): informe general de la plataforma. Las tres consultas van en una misma transacción de solo lectura
 * para que los números salgan de la misma foto de la base.
 */
@Service
@RequiredArgsConstructor
public class InformeGeneralService {

    private final InformeGeneralRepository repository;

    @Transactional(readOnly = true)
    public InformeGeneralResponse obtener() {
        return new InformeGeneralResponse(
            repository.contarBarrios(),
            repository.contarPerfiles(),
            repository.contarOperadores());
    }
}
