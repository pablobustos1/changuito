package com.tpo.almacen.repository;

import com.tpo.almacen.model.DetallePedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de {@link DetallePedido}.
 *
 * <p>No tiene endpoints propios: las lineas se crean y se borran junto con su
 * Pedido, por el {@code cascade} de la composicion (DISENO.md §4). Esta
 * interfaz existe por consistencia de la capa y para poder consultar lineas sin
 * cargar el pedido entero.</p>
 */
@Repository
public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Integer> {

    /** Lineas de un pedido, para reconstruir el comprobante. */
    List<DetallePedido> findByPedido_IdPedido(Integer idPedido);
}
