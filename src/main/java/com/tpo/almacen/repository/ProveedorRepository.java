package com.tpo.almacen.repository;

import com.tpo.almacen.model.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Acceso a datos de {@link Proveedor}. */
@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, Integer> {

    /** Listado habitual: solo los proveedores con los que se sigue operando. */
    List<Proveedor> findByActivoTrueOrderByNombreAsc();

    /** Listado completo, incluidos los dados de baja. */
    List<Proveedor> findAllByOrderByNombreAsc();

    /** Busqueda parcial por nombre entre los activos. */
    List<Proveedor> findByNombreContainingIgnoreCaseAndActivoTrue(String nombre);

    /**
     * Busca por nombre exacto, activo o no.
     *
     * <p>El control de duplicados mira tambien los dados de baja: si alguien
     * intenta dar de alta un proveedor cuyo nombre ya existe pero esta
     * inactivo, corresponde reactivarlo, no crear una segunda fila.</p>
     */
    Optional<Proveedor> findByNombreIgnoreCase(String nombre);
}
