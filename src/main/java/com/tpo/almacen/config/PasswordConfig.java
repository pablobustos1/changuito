package com.tpo.almacen.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Codificador de contrasenas.
 *
 * <p>BCrypt es una funcion de hash de un solo sentido con sal incorporada: la
 * contrasena original no se puede recuperar desde lo almacenado, y dos usuarios
 * con la misma contrasena producen hashes distintos. El hash resultante ocupa
 * 60 caracteres, holgado dentro del VARCHAR(255) de la columna contrasena.</p>
 *
 * <p>Se declara como bean para que UsuarioService dependa de la interfaz
 * PasswordEncoder y no de BCrypt directamente: cambiar de algoritmo seria
 * cambiar esta unica linea.</p>
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
