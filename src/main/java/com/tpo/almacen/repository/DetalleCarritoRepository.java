package com.tpo.almacen.repository;

import com.tpo.almacen.model.DetalleCarrito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Acceso a datos de {@link DetalleCarrito}. */
@Repository
public interface DetalleCarritoRepository extends JpaRepository<DetalleCarrito, Integer> {

    /**
     * Busca la linea de un producto dentro de un carrito.
     *
     * <p>Resuelve el caso de agregar dos veces el mismo producto: en vez de
     * crear una segunda linea, CarritoService busca la existente y le suma la
     * cantidad. Sin esto el carrito mostraria el mismo producto repetido.</p>
     */
    Optional<DetalleCarrito> findByCarrito_IdCarritoAndProducto_IdProducto(
            Integer idCarrito, Integer idProducto);
}
