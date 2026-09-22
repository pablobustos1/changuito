package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para dar de alta o modificar una categoria. */
public record CategoriaRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El detalle es obligatorio")
        @Size(max = 200, message = "El detalle no puede superar los 200 caracteres")
        String detalle
) {
}
