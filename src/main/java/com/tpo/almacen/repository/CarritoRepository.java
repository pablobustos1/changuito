package com.tpo.almacen.repository;

import com.tpo.almacen.model.Carrito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Acceso a datos de {@link Carrito}. */
@Repository
public interface CarritoRepository extends JpaRepository<Carrito, Integer> {

    /**
     * Carrito de un usuario.
     *
     * <p>Devuelve {@code Optional} porque un usuario recien registrado todavia
     * no tiene carrito: CarritoService lo crea la primera vez que agrega algo.</p>
     *
     * <p>Que sea uno solo es una invariante de negocio
     * (CONTEXTO_NEGOCIO.md §6), no una restriccion de la base: la tabla
     * CARRITO no tiene UNIQUE sobre idUsuario. La garantiza CarritoService,
     * que reutiliza el carrito existente en vez de crear uno nuevo, y lo vacia
     * al confirmar en lugar de borrarlo.</p>
     */
    Optional<Carrito> findByUsuario_IdUsuario(Integer idUsuario);
}
