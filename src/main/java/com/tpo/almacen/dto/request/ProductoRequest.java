package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Datos para dar de alta o modificar un producto.
 *
 * <p><b>{@code stockActual} solo se toma en el alta.</b> En la modificacion
 * ProductoService lo ignora, porque DISENO.md §4 establece que el stock nunca
 * se edita a mano: cambia unicamente por eventos de negocio, como la
 * confirmacion de un pedido. Permitir editarlo por endpoint dejaria el stock y
 * los MovimientoStock contando historias distintas.</p>
 */
public record ProductoRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @NotBlank(message = "El detalle es obligatorio")
        @Size(max = 200, message = "El detalle no puede superar los 200 caracteres")
        String detalle,

        /* DECIMAL(10,2) admite 8 digitos enteros y 2 decimales. */
        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor a cero")
        @Digits(integer = 8, fraction = 2, message = "El precio admite hasta 8 enteros y 2 decimales")
        BigDecimal precio,

        @NotNull(message = "El stock inicial es obligatorio")
        @Min(value = 0, message = "El stock no puede ser negativo")
        Integer stockActual,

        @NotNull(message = "La categoria es obligatoria")
        Integer idCategoria,

        /** Opcional: ruta o URL de la foto. {@code null} o vacio la deja sin foto. */
        @Size(max = 255, message = "La imagen no puede superar los 255 caracteres")
        String imagen
) {
}
