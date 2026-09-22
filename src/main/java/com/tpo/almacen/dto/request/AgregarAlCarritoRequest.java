package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Producto y cantidad a agregar al carrito.
 *
 * <p>La cantidad minima es 1: agregar cero unidades no es una operacion valida,
 * es no hacer nada. Para sacar un producto esta la operacion de eliminar la
 * linea, no mandar cantidad cero.</p>
 *
 * <p>Que el producto exista, este disponible y tenga stock son reglas de
 * negocio: las valida CarritoService, no estas anotaciones.</p>
 */
public record AgregarAlCarritoRequest(

        @NotNull(message = "El producto es obligatorio")
        Integer idProducto,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        Integer cantidad
) {
}
