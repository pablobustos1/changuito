package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Una linea de la orden de compra: que producto se le pide al proveedor, en que
 * cantidad y a que precio de compra.
 *
 * <p>Es la fuente de la reposicion: cuando el PedidoProveedor pase a
 * "recibido", habra que recorrer estas lineas sumando {@code cantidad} al stock
 * de cada producto y registrando un MovimientoStock de entrada por cada una. El
 * ciclo de reposicion queda fuera del alcance de esta entrega.</p>
 *
 * <p>Sin endpoints propios: se gestiona a traves de su PedidoProveedor
 * (DISENO.md §4).</p>
 *
 * <p>Tabla: {@code DETALLEPEDIDOPROVEEDOR}</p>
 */
@Entity
@Table(name = "DETALLEPEDIDOPROVEEDOR")
public class DetallePedidoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetallePedidoProveedor")
    private Integer idDetallePedidoProveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPedidoProveedor", nullable = false)
    private PedidoProveedor pedidoProveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto", nullable = false)
    private Producto producto;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    /** Precio pactado con el proveedor, congelado en la orden. */
    @Column(name = "precioCompra", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioCompra;

    @Column(name = "subTotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subTotal;

    public DetallePedidoProveedor() {
    }

    public DetallePedidoProveedor(Producto producto, Integer cantidad,
                                  BigDecimal precioCompra, BigDecimal subTotal) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioCompra = precioCompra;
        this.subTotal = subTotal;
    }

    public Integer getIdDetallePedidoProveedor() { return idDetallePedidoProveedor; }
    public void setIdDetallePedidoProveedor(Integer id) { this.idDetallePedidoProveedor = id; }

    public PedidoProveedor getPedidoProveedor() { return pedidoProveedor; }
    public void setPedidoProveedor(PedidoProveedor p) { this.pedidoProveedor = p; }

    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public BigDecimal getPrecioCompra() { return precioCompra; }
    public void setPrecioCompra(BigDecimal precioCompra) { this.precioCompra = precioCompra; }

    public BigDecimal getSubTotal() { return subTotal; }
    public void setSubTotal(BigDecimal subTotal) { this.subTotal = subTotal; }
}
