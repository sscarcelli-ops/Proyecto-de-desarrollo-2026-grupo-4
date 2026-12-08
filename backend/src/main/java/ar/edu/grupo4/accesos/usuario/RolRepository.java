package ar.edu.grupo4.accesos.usuario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Roles del sistema (ADMIN, OPERADOR, GUARDIA, EMPRESA, MONOTRIBUTISTA), cargados por migración. Se buscan por código. */
public interface RolRepository extends JpaRepository<Rol, Short> {

    Optional<Rol> findByCodigo(String codigo);
}
