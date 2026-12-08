package ar.edu.grupo4.accesos.ubicacion;

import org.springframework.data.jpa.repository.JpaRepository;

/** Provincias del catálogo (T-11). Solo lectura: los datos se cargan por migración. */
public interface ProvinciaRepository extends JpaRepository<Provincia, String> {
}
