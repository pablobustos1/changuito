package com.tpo.almacen.repository;

import com.tpo.almacen.model.DetallePedidoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de {@link DetallePedidoProveedor}.
 *
 * <p>Sin endpoints propios: se gestiona a traves de su PedidoProveedor, igual
 * que {@link DetallePedidoRepository} respecto de Pedido.</p>
 */
@Repository
public interface DetallePedidoProveedorRepository
        extends JpaRepository<DetallePedidoProveedor, Integer> {

    List<DetallePedidoProveedor> findByPedidoProveedor_IdPedidoProveedor(Integer id);
}
