package com.tpo.almacen.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Enlace de un solo uso para restablecer una contrasena sin sesion.
 *
 * <p>Se guarda el hash SHA-256 del token, nunca el token en claro (igual
 * motivo que {@code Usuario.contrasena}, aunque con un hash mas rapido: el
 * token no lo elige una persona, nace con suficiente entropia como para que
 * no haga falta un algoritmo lento como BCrypt, y las consultas por igualdad
 * exacta de un hash lento serian innecesariamente costosas). El token en
 * claro viaja una sola vez, por correo, y no se persiste en ningun lado.</p>
 *
 * <p>Tabla: {@code TOKENRESETCONTRASENA}</p>
 */
@Entity
@Table(name = "TOKENRESETCONTRASENA")
public class TokenResetContrasena {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idToken")
    private Integer idToken;

    @Column(name = "tokenHash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @Column(name = "creado", nullable = false)
    private LocalDateTime creado;

    @Column(name = "expiracion", nullable = false)
    private LocalDateTime expiracion;

    @Column(name = "usado", nullable = false)
    private Boolean usado = false;

    public TokenResetContrasena() {
    }

    public TokenResetContrasena(String tokenHash, Usuario usuario, LocalDateTime expiracion) {
        this.tokenHash = tokenHash;
        this.usuario = usuario;
        this.creado = LocalDateTime.now();
        this.expiracion = expiracion;
        this.usado = false;
    }

    public Integer getIdToken() { return idToken; }

    public String getTokenHash() { return tokenHash; }

    public Usuario getUsuario() { return usuario; }

    public LocalDateTime getCreado() { return creado; }

    public LocalDateTime getExpiracion() { return expiracion; }

    public Boolean getUsado() { return usado; }
    public void setUsado(Boolean usado) { this.usado = usado; }

    public boolean esValido() {
        return !Boolean.TRUE.equals(usado) && expiracion.isAfter(LocalDateTime.now());
    }
}
