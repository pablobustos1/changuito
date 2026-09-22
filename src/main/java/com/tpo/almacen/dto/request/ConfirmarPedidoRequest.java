package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para confirmar el carrito y generar el pedido.
 *
 * <p>Solo lleva la direccion de envio. El medio de pago no se pide: esta
 * entrega usa el predeterminado, y el pedido queda directamente como pagado.
 * Cuando se incorporen los medios de pago, este record suma un
 * {@code idMedioPago} y no cambia nada mas.</p>
 */
public record ConfirmarPedidoRequest(

        @NotBlank(message = "La direccion de envio es obligatoria")
        @Size(max = 255, message = "La direccion no puede superar los 255 caracteres")
        String direccion
) {
}
