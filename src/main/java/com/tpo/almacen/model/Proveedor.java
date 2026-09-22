package com.tpo.almacen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Proveedor que abastece al almacen.
 *
 * <p>Interviene en dos puntos del flujo del Administrador
 * (CONTEXTO_NEGOCIO.md §4): en el alta de relaciones ProductoProveedor (que
 * proveedor abastece que producto y a que precio de compra) y como destinatario
 * de los PedidoProveedor, las ordenes de compra con las que se repone el
 * stock.</p>
 *
 * <p>Igual que Categoria, no conoce a las entidades que lo referencian: la
 * clave foranea vive del lado de ProductoProveedor y PedidoProveedor.</p>
 *
 * <p>Tabla: {@code PROVEEDOR}</p>
 */
@Entity
@Table(name = "PROVEEDOR")
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idProveedor")
    private Integer idProveedor;

    /** Razon social o nombre comercial del proveedor. */
    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    /** Domicilio del proveedor. */
    @Column(name = "direccion", nullable = false, length = 255)
    private String direccion;

    /** Telefono de contacto. Se guarda como texto, no como numero: puede
     *  incluir prefijos, guiones o un cero inicial que se perderia. */
    @Column(name = "telefono", nullable = false, length = 20)
    private String telefono;

    /**
     * Si se sigue operando con este proveedor.
     *
     * <p>La baja de proveedores es logica: se apaga esta bandera en vez de
     * borrar la fila, para no perder el historial de ordenes de compra que lo
     * referencian.</p>
     *
     * <p>Se llama {@code activo} y no {@code disponible} porque no es el mismo
     * concepto que {@link Producto#getDisponible()}. Aquel indica si el producto
     * se puede comprar, y lo apagan dos cosas distintas: la baja del
     * administrador y el stock en cero. Este indica unicamente si el proveedor
     * sigue siendo parte de la operacion.</p>
     */
    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    public Proveedor() {
    }

    public Proveedor(String nombre, String direccion, String telefono) {
        this.nombre = nombre;
        this.direccion = direccion;
        this.telefono = telefono;
        this.activo = true;
    }

    public Integer getIdProveedor() {
        return idProveedor;
    }

    public void setIdProveedor(Integer idProveedor) {
        this.idProveedor = idProveedor;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}
