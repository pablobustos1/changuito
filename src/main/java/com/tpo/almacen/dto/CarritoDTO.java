package com.tpo.almacen.dto;

import com.tpo.almacen.model.Carrito;

import java.math.BigDecimal;
import java.util.List;

/**
 * Carrito completo con sus lineas y el total.
 *
 * @param cantidadItems suma de las cantidades de todas las lineas. Es un dato
 *        derivado, no una columna: se calcula aca para que el cliente no tenga
 *        que recorrer la lista sumando.
 * @param sumaTotal total del carrito (CONTEXTO_NEGOCIO.md, caso de uso "el
 *        total del carrito"). Sale de la columna, que mantiene CarritoService.
 */
public record CarritoDTO(
        Integer idCarrito,
        Integer idUsuario,
        List<DetalleCarritoDTO> detalles,
        Integer cantidadItems,
        BigDecimal sumaTotal
) {
    /**
     * Construye el DTO recorriendo las lineas del carrito.
     *
     * <p>Este recorrido es lo que fuerza la carga de la coleccion LAZY, y por
     * eso tiene que pasar dentro de la transaccion. Es exactamente el trabajo
     * que {@code open-in-view=false} obliga a hacer en el Service en vez de
     * dejarlo para el momento de serializar.</p>
     */
    public static CarritoDTO desdeEntidad(Carrito carrito) {
        List<DetalleCarritoDTO> lineas = carrito.getDetalles().stream()
                .map(DetalleCarritoDTO::desdeEntidad)
                .toList();

        int items = carrito.getDetalles().stream()
                .mapToInt(d -> d.getCantidad() != null ? d.getCantidad() : 0)
                .sum();

        return new CarritoDTO(
                carrito.getIdCarrito(),
                carrito.getUsuario() != null ? carrito.getUsuario().getIdUsuario() : null,
                lineas,
                items,
                carrito.getSumaTotal()
        );
    }
}
