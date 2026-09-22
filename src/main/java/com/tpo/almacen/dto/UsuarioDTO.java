package com.tpo.almacen.dto;

import com.tpo.almacen.model.Usuario;

/**
 * Datos publicos de un usuario.
 *
 * <p><b>No incluye la contrasena.</b> Es el ejemplo mas directo de por que
 * existe este patron: la entidad {@link Usuario} tiene el hash BCrypt, y este
 * DTO simplemente no tiene donde ponerlo. No hay forma de filtrarlo por
 * descuido.</p>
 *
 * @param rol denominacion del rol ("Cliente" o "Administrador"), aplanada desde
 *            la entidad Rol para no obligar al cliente de la API a navegar un
 *            objeto anidado por un unico dato
 */
public record UsuarioDTO(
        Integer idUsuario,
        String nombre,
        String apellido,
        String email,
        String telefono,
        String rol
) {
    /**
     * Construye el DTO desde la entidad.
     *
     * <p>Toca {@code usuario.getRol()}, que es LAZY, asi que hay que invocarlo
     * dentro de la transaccion del Service. Fuera de ella lanzaria
     * {@code LazyInitializationException}.</p>
     */
    public static UsuarioDTO desdeEntidad(Usuario usuario) {
        return new UsuarioDTO(
                usuario.getIdUsuario(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getEmail(),
                usuario.getTelefono(),
                usuario.getRol() != null ? usuario.getRol().getTipo() : null
        );
    }
}
