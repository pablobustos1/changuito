package com.tpo.almacen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos para dar de alta o modificar un proveedor. */
public record ProveedorRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @NotBlank(message = "La direccion es obligatoria")
        @Size(max = 255, message = "La direccion no puede superar los 255 caracteres")
        String direccion,

        /* Mismo criterio que el telefono de Usuario, por consistencia. */
        @NotBlank(message = "El telefono es obligatorio")
        @Pattern(regexp = "\\d{10}",
                message = "El telefono debe tener exactamente 10 digitos, solo numeros")
        String telefono
) {
}
