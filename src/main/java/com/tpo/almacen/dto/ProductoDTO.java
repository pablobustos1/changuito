package com.tpo.almacen.dto;

import com.tpo.almacen.model.Producto;

import java.math.BigDecimal;

/**
 * Producto tal como lo ve un cliente de la API.
 *
 * <p>La categoria viene aplanada en dos campos, {@code idCategoria} y
 * {@code nombreCategoria}, en vez de como objeto anidado: el id sirve para
 * filtrar y el nombre para mostrar, y evita arrastrar una entidad entera por dos
 * datos.</p>
 */
public record ProductoDTO(
        Integer idProducto,
        String nombre,
        String detalle,
        BigDecimal precio,
        Integer stockActual,
        Boolean disponible,
        Integer idCategoria,
        String nombreCategoria,
        String imagen
) {
    /** Invocar dentro de la transaccion: {@code getCategoria()} es LAZY. */
    public static ProductoDTO desdeEntidad(Producto producto) {
        return new ProductoDTO(
                producto.getIdProducto(),
                producto.getNombre(),
                producto.getDetalle(),
                producto.getPrecio(),
                producto.getStockActual(),
                producto.getDisponible(),
                producto.getCategoria() != null ? producto.getCategoria().getIdCategoria() : null,
                producto.getCategoria() != null ? producto.getCategoria().getNombre() : null,
                producto.getImagen()
        );
    }
}
