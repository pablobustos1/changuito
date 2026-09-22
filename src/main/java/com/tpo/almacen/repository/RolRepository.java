package com.tpo.almacen.repository;

import com.tpo.almacen.model.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Acceso a datos de {@link Rol}. */
@Repository
public interface RolRepository extends JpaRepository<Rol, Integer> {

    /**
     * Busca un rol por su denominacion. Lo usa el registro de usuarios para
     * asignar el rol Cliente por defecto (CONTEXTO_NEGOCIO.md §2) sin depender
     * de que el id sea 1.
     */
    Optional<Rol> findByTipo(String tipo);
}
