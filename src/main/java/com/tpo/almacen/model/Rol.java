package com.tpo.almacen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Rol de un usuario dentro del sistema.
 *
 * <p>CONTEXTO_NEGOCIO.md §2 define dos roles con flujos distintos: Cliente
 * (navega el catalogo, compra, gestiona su carrito) y Administrador (gestiona
 * el catalogo, los proveedores y la reposicion de stock; no compra).</p>
 *
 * <p>Se modela como entidad y no como enum porque asi lo define DISENO.md §2 y
 * porque la tabla ROL existe en el esquema: los roles son datos, no codigo, y
 * agregar uno nuevo no deberia obligar a recompilar.</p>
 *
 * <p>Tabla: {@code ROL}</p>
 */
@Entity
@Table(name = "ROL")
public class Rol {

    /**
     * Clave primaria. {@code IDENTITY} delega la generacion del valor al
     * {@code AUTO_INCREMENT} de MySQL: el numero lo asigna la base al insertar,
     * no Hibernate.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRol")
    private Integer idRol;

    /** Denominacion del rol: "Cliente" o "Administrador". */
    @Column(name = "tipo", nullable = false, length = 50)
    private String tipo;

    /**
     * Constructor sin argumentos exigido por JPA: Hibernate instancia la
     * entidad por reflexion antes de poblar sus campos.
     */
    public Rol() {
    }

    public Rol(String tipo) {
        this.tipo = tipo;
    }

    public Integer getIdRol() {
        return idRol;
    }

    public void setIdRol(Integer idRol) {
        this.idRol = idRol;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }
}
