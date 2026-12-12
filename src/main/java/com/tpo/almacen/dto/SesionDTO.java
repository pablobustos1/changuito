package com.tpo.almacen.dto;

/**
 * Respuesta de un login exitoso: los datos del usuario mas el token de
 * sesion que hay que mandar en el header {@code Authorization: Bearer} de
 * cada pedido privado a partir de ahora (ver
 * {@code com.tpo.almacen.security.JwtAuthFilter}).
 */
public record SesionDTO(UsuarioDTO usuario, String token) {
}
