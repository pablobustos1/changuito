package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Credenciales para iniciar sesion.
 *
 * <p>El login de esta entrega es simple: se valida email y contrasena contra la
 * base y se devuelve el UsuarioDTO. Sin JWT ni sesiones — eso queda para la
 * Etapa 2.</p>
 */
public record LoginRequest(

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato valido")
        String email,

        @NotBlank(message = "La contrasena es obligatoria")
        String contrasena
) {
}
