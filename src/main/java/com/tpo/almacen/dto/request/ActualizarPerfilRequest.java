package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos editables del perfil de una cuenta ya existente.
 *
 * <p>No incluye email ni contraseña: el email es la credencial de login y
 * cambiarlo acá abriria una puerta lateral para pisar la cuenta de otro; la
 * contraseña tiene su propio endpoint, que exige la actual (ver
 * {@code UsuarioController}).</p>
 */
public record ActualizarPerfilRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
        String apellido,

        @NotBlank(message = "El telefono es obligatorio")
        @Pattern(regexp = "\\d{10}",
                message = "El telefono debe tener exactamente 10 digitos, solo numeros")
        String telefono
) {
}
