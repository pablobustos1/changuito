package com.tpo.almacen.dto;

import com.tpo.almacen.model.DetalleCarrito;

import java.math.BigDecimal;

/**
 * Una linea del carrito.
 *
 * @param precioActual precio vigente del producto en este momento.
 *        <p>Se llama asi, y no {@code precioUnitario}, para marcar la
 *        diferencia con {@link DetallePedidoDTO}: el carrito <b>no</b> congela
 *        precios. Si el almacen cambia un precio, el carrito lo refleja al
 *        recalcularse. El congelamiento ocurre recien al confirmar, en
 *        DetallePedido (CONTEXTO_NEGOCIO.md §6).</p>
 * @param stockDisponible stock del producto al momento de la consulta, para que
 *        el cliente sepa antes de confirmar si va a poder llevarlo. El carrito
 *        no reserva stock (CONTEXTO_NEGOCIO.md §3.3), asi que es informativo.
 */
public record DetalleCarritoDTO(
        Integer idDetalleCarrito,
        Integer idProducto,
        String nombreProducto,
        BigDecimal precioActual,
        Integer cantidad,
        BigDecimal subTotal,
        Integer stockDisponible
) {
    /** Invocar dentro de la transaccion: {@code getProducto()} es LAZY. */
    public static DetalleCarritoDTO desdeEntidad(DetalleCarrito detalle) {
        var producto = detalle.getProducto();
        return new DetalleCarritoDTO(
                detalle.getIdDetalleCarrito(),
                producto != null ? producto.getIdProducto() : null,
                producto != null ? producto.getNombre() : null,
                producto != null ? producto.getPrecio() : null,
                detalle.getCantidad(),
                detalle.getSubTotal(),
                producto != null ? producto.getStockActual() : null
        );
    }
}
