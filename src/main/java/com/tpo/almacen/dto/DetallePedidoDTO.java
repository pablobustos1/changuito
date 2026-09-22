package com.tpo.almacen.dto;

import com.tpo.almacen.model.DetallePedido;

import java.math.BigDecimal;

/**
 * Una linea del comprobante.
 *
 * @param precioUnitario precio <b>congelado</b> al momento de confirmar la
 *        compra. Sale de la columna de DetallePedido, no de
 *        {@code producto.precio}: si el producto cambio de precio despues, el
 *        comprobante sigue mostrando lo que el cliente pago
 *        (CONTEXTO_NEGOCIO.md §6).
 * @param nombreProducto nombre copiado del producto. Se muestra el actual; el
 *        dato historicamente fiel del comprobante es el precio, que si esta
 *        congelado en la columna.
 */
public record DetallePedidoDTO(
        Integer idDetallePedido,
        Integer idProducto,
        String nombreProducto,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal subTotal
) {
    /** Invocar dentro de la transaccion: {@code getProducto()} es LAZY. */
    public static DetallePedidoDTO desdeEntidad(DetallePedido detalle) {
        var producto = detalle.getProducto();
        return new DetallePedidoDTO(
                detalle.getIdDetallePedido(),
                producto != null ? producto.getIdProducto() : null,
                producto != null ? producto.getNombre() : null,
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubTotal()
        );
    }
}
