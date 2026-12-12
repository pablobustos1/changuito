package com.tpo.almacen.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Emite y valida el token de sesion (JWT, HMAC-SHA256).
 *
 * <p>No depende de spring-boot-starter-security (ver pom.xml): la firma y
 * verificacion las hace directamente la libreria jjwt. El token lleva el id
 * del usuario como subject y su rol como claim, que es todo lo que
 * {@link ContextoAutenticacion} necesita para decidir permisos sin volver a
 * consultar la base en cada pedido.</p>
 */
@Component
public class JwtService {

    private final SecretKey clave;
    private final long expiracionMinutos;

    public JwtService(
            @Value("${app.jwt.secret}") String secreto,
            @Value("${app.jwt.expiracion-minutos}") long expiracionMinutos) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMinutos = expiracionMinutos;
    }

    /** Datos minimos que trae el token una vez validado. */
    public record Claims(Integer idUsuario, String rol) {
    }

    public String generar(Integer idUsuario, String rol) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(idUsuario.toString())
                .claim("rol", rol)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(expiracionMinutos, ChronoUnit.MINUTES)))
                .signWith(clave)
                .compact();
    }

    /**
     * Verifica la firma y el vencimiento y devuelve los datos del token.
     *
     * @throws JwtException si el token esta mal formado, la firma no
     *         coincide o ya vencio — {@link JwtAuthFilter} la atrapa y la
     *         traduce en "sesion invalida" en vez de dejarla subir.
     */
    public Claims validar(String token) {
        var cuerpo = Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return new Claims(Integer.valueOf(cuerpo.getSubject()), cuerpo.get("rol", String.class));
    }
}
