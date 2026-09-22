package com.tpo.almacen.repository;

import com.tpo.almacen.model.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Acceso a datos de {@link Proveedor}. */
@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, Integer> {

    /** Busqueda parcial por nombre para el listado del administrador. */
    List<Proveedor> findByNombreContainingIgnoreCase(String nombre);

    /** Control de duplicados antes de dar de alta. */
    boolean existsByNombreIgnoreCase(String nombre);
}
