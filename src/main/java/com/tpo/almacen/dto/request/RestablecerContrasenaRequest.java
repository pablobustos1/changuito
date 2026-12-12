package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para consumir el enlace de restablecimiento y fijar la contrasena nueva. */
public record RestablecerContrasenaRequest(

        @NotBlank(message = "El token es obligatorio")
        String token,

        @NotBlank(message = "La contrasena nueva es obligatoria")
        @Size(min = 6, max = 100, message = "La contrasena debe tener entre 6 y 100 caracteres")
        String contrasenaNueva
) {
}
