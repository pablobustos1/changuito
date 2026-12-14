package com.tpo.almacen.repository;

import com.tpo.almacen.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Acceso a datos de {@link Pedido}. */
@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    /**
     * Historial de compras de un usuario, del mas reciente al mas viejo.
     *
     * <p>El historial se arma sobre Pedido y no sobre Carrito: el carrito es
     * transitorio y se reutiliza, mientras que cada pedido es un comprobante
     * inmutable (CONTEXTO_NEGOCIO.md §3.7).</p>
     */
    List<Pedido> findByUsuario_IdUsuarioOrderByFechaDesc(Integer idUsuario);

    /** Listado por estado, para el administrador. */
    List<Pedido> findByEstadoIgnoreCaseOrderByFechaDesc(String estado);

    /** Historial de ventas completo, para el administrador: mismo orden que el de un usuario. */
    List<Pedido> findAllByOrderByFechaDesc();
}
