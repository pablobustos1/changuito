package com.tpo.almacen.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Lee el header {@code Authorization: Bearer <token>} de cada pedido y deja
 * la identidad en {@link ContextoAutenticacion} para que la consulte
 * cualquier capa de abajo.
 *
 * <p>Se registra solo: Spring Boot envuelve cualquier bean {@code Filter} en
 * un {@code FilterRegistrationBean} con patron {@code /*} automaticamente, sin
 * hacer falta spring-boot-starter-security ni una cadena de filtros propia
 * (ver pom.xml).</p>
 *
 * <p>Un token ausente no rompe nada: la mayoria de las rutas de este backend
 * son publicas (catalogo, categorias) y nunca llaman a
 * {@code ContextoAutenticacion.exigirAutenticado()}. Un token presente pero
 * invalido o vencido tampoco frena el pedido aca — se guarda la marca y es
 * recien {@code exigirAutenticado()}, en la ruta que de verdad necesita
 * sesion, quien convierte eso en 401 con el mensaje adecuado.</p>
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIJO_BEARER = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain cadena) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith(PREFIJO_BEARER)) {
            String token = header.substring(PREFIJO_BEARER.length());
            try {
                JwtService.Claims claims = jwtService.validar(token);
                ContextoAutenticacion.establecer(
                        new ContextoAutenticacion.Identidad(claims.idUsuario(), claims.rol(), false));
            } catch (RuntimeException tokenInvalido) {
                ContextoAutenticacion.establecer(
                        new ContextoAutenticacion.Identidad(null, null, true));
            }
        }

        try {
            cadena.doFilter(request, response);
        } finally {
            ContextoAutenticacion.limpiar();
        }
    }
}
