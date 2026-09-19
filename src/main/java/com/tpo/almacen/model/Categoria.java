package com.tpo.almacen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Categoria del catalogo (almacen, bebidas, limpieza, etc.).
 *
 * <p>Agrupa productos para que el cliente pueda filtrar el catalogo
 * (CONTEXTO_NEGOCIO.md §3.2). La relacion se declara del lado de Producto,
 * que es quien tiene la clave foranea: DISENO.md §3 la define como
 * {@code Producto[*] -> Categoria[1]}, con la flecha en Producto.</p>
 *
 * <p>Por eso esta clase no conoce a Producto. Es una asociacion dirigida en un
 * solo sentido, no una bidireccional: nada en el negocio necesita preguntarle a
 * una categoria cuales son sus productos, y evitarlo ahorra tener que mantener
 * los dos lados sincronizados.</p>
 *
 * <p>Tabla: {@code CATEGORIA}</p>
 */
@Entity
@Table(name = "CATEGORIA")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCategoria")
    private Integer idCategoria;

    /** Nombre visible de la categoria. */
    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    /** Descripcion de que agrupa la categoria. */
    @Column(name = "detalle", nullable = false, length = 200)
    private String detalle;

    public Categoria() {
    }

    public Categoria(String nombre, String detalle) {
        this.nombre = nombre;
        this.detalle = detalle;
    }

    public Integer getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(Integer idCategoria) {
        this.idCategoria = idCategoria;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }
}
