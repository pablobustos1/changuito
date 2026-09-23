package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos para registrar un usuario nuevo.
 *
 * <p>No incluye el rol: el registro publico siempre crea un Cliente
 * (CONTEXTO_NEGOCIO.md §2). Si el rol viniera en el cuerpo de la peticion,
 * cualquiera podria darse de alta como Administrador.</p>
 */
public record UsuarioRegistroRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
        String apellido,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato valido")
        @Size(max = 150, message = "El email no puede superar los 150 caracteres")
        String email,

        /* Exactamente 10 digitos y nada mas: sin guiones, espacios ni prefijo.
         * Al estar en el DTO, la regla vale para la API y para el menu de
         * consola, que valida contra estas mismas anotaciones. */
        @NotBlank(message = "El telefono es obligatorio")
        @Pattern(regexp = "\\d{10}",
                message = "El telefono debe tener exactamente 10 digitos, solo numeros")
        String telefono,

        /* El limite de 255 de la columna aplica al hash BCrypt, que ocupa 60
         * caracteres. El maximo de aca es sobre la contrasena en claro. */
        @NotBlank(message = "La contrasena es obligatoria")
        @Size(min = 6, max = 100, message = "La contrasena debe tener entre 6 y 100 caracteres")
        String contrasena
) {
}
