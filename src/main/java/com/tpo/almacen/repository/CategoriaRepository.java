package com.tpo.almacen.repository;

import com.tpo.almacen.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Acceso a datos de {@link Categoria}. */
@Repository
public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    /** Evita dar de alta dos categorias con el mismo nombre. */
    Optional<Categoria> findByNombreIgnoreCase(String nombre);
}
