package com.tpo.almacen.repository;

import com.tpo.almacen.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Acceso a datos de {@link Usuario}. */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    /**
     * Busca un usuario por email. Es la consulta del login: el email es la
     * credencial, y la columna tiene UNIQUE, por eso devuelve como maximo uno.
     */
    Optional<Usuario> findByEmail(String email);

    /**
     * Control de duplicados en el registro. Se pregunta antes de insertar para
     * poder responder un error claro en vez de dejar que explote la restriccion
     * UNIQUE de la base con un mensaje del driver.
     */
    boolean existsByEmail(String email);
}
