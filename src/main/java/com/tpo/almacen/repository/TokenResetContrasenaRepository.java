package com.tpo.almacen.repository;

import com.tpo.almacen.model.TokenResetContrasena;
import com.tpo.almacen.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Acceso a datos de {@link TokenResetContrasena}. */
@Repository
public interface TokenResetContrasenaRepository extends JpaRepository<TokenResetContrasena, Integer> {

    Optional<TokenResetContrasena> findByTokenHash(String tokenHash);

    /** Tokens no usados de un usuario, para invalidarlos al emitir uno nuevo. */
    List<TokenResetContrasena> findByUsuarioAndUsadoFalse(Usuario usuario);

    /** El mas reciente emitido para un usuario, para el throttling de reenvio. */
    Optional<TokenResetContrasena> findFirstByUsuarioOrderByCreadoDesc(Usuario usuario);
}
