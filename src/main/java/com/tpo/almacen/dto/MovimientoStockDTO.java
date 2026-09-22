package com.tpo.almacen.dto;

import com.tpo.almacen.model.MovimientoStock;

import java.time.LocalDateTime;

/**
 * Un movimiento de stock, para la auditoria del administrador.
 *
 * <p>Este DTO no figura en la lista de DISENO.md §5.2, que enumera seis. Se
 * agrega porque es <b>tecnicamente necesario</b>: {@link MovimientoStock} tiene
 * una relacion LAZY con Producto, y con {@code open-in-view=false} devolver la
 * entidad desde un Controller falla al serializarla, porque la sesion de
 * Hibernate ya se cerro.</p>
 *
 * <p>Es justamente el segundo motivo por el que existe el patron. Categoria y
 * Proveedor si se exponen como entidades porque no tienen relaciones que
 * resolver.</p>
 */
public record MovimientoStockDTO(
        Integer idMovimiento,
        Integer idProducto,
        String nombreProducto,
        String tipo,
        Integer cantidad,
        String detalle,
        LocalDateTime fecha
) {
    /** Invocar dentro de la transaccion: {@code getProducto()} es LAZY. */
    public static MovimientoStockDTO desdeEntidad(MovimientoStock movimiento) {
        var producto = movimiento.getProducto();
        return new MovimientoStockDTO(
                movimiento.getIdMovimiento(),
                producto != null ? producto.getIdProducto() : null,
                producto != null ? producto.getNombre() : null,
                movimiento.getTipo(),
                movimiento.getCantidad(),
                movimiento.getDetalle(),
                movimiento.getFecha()
        );
    }
}
