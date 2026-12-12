package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para cambiar la contrasena estando logueado.
 *
 * <p>Pide la contrasena actual a proposito: conocer el id de la cuenta (o
 * tener permiso de Administrador sobre ella) no alcanza para cambiarle la
 * contrasena a nadie. {@link com.tpo.almacen.service.UsuarioService} la
 * valida contra el hash guardado antes de aceptar la nueva.</p>
 */
public record CambiarContrasenaRequest(

        @NotBlank(message = "La contrasena actual es obligatoria")
        String contrasenaActual,

        @NotBlank(message = "La contrasena nueva es obligatoria")
        @Size(min = 6, max = 100, message = "La contrasena debe tener entre 6 y 100 caracteres")
        String contrasenaNueva
) {
}
