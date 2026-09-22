package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Una linea del carrito: un producto y la cantidad que el usuario quiere.
 *
 * <p>Parte debil de la composicion con Carrito. Su ciclo de vida lo gobierna el
 * carrito: no tiene endpoints propios ni existe por fuera de el.</p>
 *
 * <p>A diferencia de DetallePedido, esta linea <b>no</b> congela el precio:
 * lee el precio actual del producto cada vez que se recalcula. Es correcto,
 * porque el carrito todavia no es una compra — si el almacen cambia un precio,
 * el carrito debe reflejarlo antes de confirmar.</p>
 *
 * <p>Tabla: {@code DETALLECARRITO}</p>
 */
@Entity
@Table(name = "DETALLECARRITO")
public class DetalleCarrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetalleCarrito")
    private Integer idDetalleCarrito;

    /** Dueno de la relacion: aca vive la clave foranea idCarrito. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCarrito", nullable = false)
    private Carrito carrito;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto", nullable = false)
    private Producto producto;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad = 1;

    /** cantidad x precio actual del producto. Lo calcula CarritoService. */
    @Column(name = "subTotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subTotal = BigDecimal.ZERO;

    public DetalleCarrito() {
    }

    public DetalleCarrito(Producto producto, Integer cantidad, BigDecimal subTotal) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.subTotal = subTotal;
    }

    public Integer getIdDetalleCarrito() { return idDetalleCarrito; }
    public void setIdDetalleCarrito(Integer id) { this.idDetalleCarrito = id; }

    public Carrito getCarrito() { return carrito; }
    public void setCarrito(Carrito carrito) { this.carrito = carrito; }

    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public BigDecimal getSubTotal() { return subTotal; }
    public void setSubTotal(BigDecimal subTotal) { this.subTotal = subTotal; }
}
