package ar.edu.grupo4.accesos.ubicacion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Localidades del catálogo (T-11). Solo lectura: los datos se cargan por migración. */
public interface LocalidadRepository extends JpaRepository<Localidad, String> {

    /** Las de una provincia, por nombre; el departamento desempata las localidades que se llaman igual. */
    List<Localidad> findByProvinciaIdOrderByNombreAscDepartamentoAsc(String provinciaId);
}
