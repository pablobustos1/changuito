package com.tpo.almacen.dto;

import com.tpo.almacen.model.Pedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Comprobante completo de una compra.
 *
 * @param medioPago tipo del medio de pago. En esta entrega siempre
 *        "Transferencia", el predeterminado, porque todavia no hay seleccion de
 *        medio de pago.
 */
public record PedidoDTO(
        Integer idPedido,
        Integer idUsuario,
        String nombreUsuario,
        LocalDateTime fecha,
        String estado,
        String direccion,
        String medioPago,
        BigDecimal total,
        List<DetallePedidoDTO> detalles
) {
    /** Invocar dentro de la transaccion: recorre la coleccion LAZY de lineas. */
    public static PedidoDTO desdeEntidad(Pedido pedido) {
        List<DetallePedidoDTO> lineas = pedido.getDetalles().stream()
                .map(DetallePedidoDTO::desdeEntidad)
                .toList();

        var usuario = pedido.getUsuario();

        return new PedidoDTO(
                pedido.getIdPedido(),
                usuario != null ? usuario.getIdUsuario() : null,
                usuario != null ? usuario.getNombre() + " " + usuario.getApellido() : null,
                pedido.getFecha(),
                pedido.getEstado(),
                pedido.getDireccion(),
                pedido.getMedioPago() != null ? pedido.getMedioPago().getTipo() : null,
                pedido.getTotal(),
                lineas
        );
    }
}
