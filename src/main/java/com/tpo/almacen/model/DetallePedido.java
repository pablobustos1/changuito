package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Una linea del comprobante: que producto se compro, cuantos y a que precio.
 *
 * <p>No tiene endpoints propios: se crea y se gestiona siempre a traves de su
 * Pedido (DISENO.md §4).</p>
 *
 * <p>La diferencia clave con DetalleCarrito es {@code precioUnitario}. Aca el
 * precio queda <b>congelado</b> al momento de confirmar
 * (CONTEXTO_NEGOCIO.md §6): la linea guarda su propia copia en vez de leer
 * {@code producto.precio}. Si despues cambia el precio del producto, este
 * comprobante no se altera.</p>
 *
 * <p>Esa es tambien la razon por la que el total no se calcula al vuelo
 * sumando precios actuales: un comprobante tiene que poder reimprimirse identico
 * meses despues.</p>
 *
 * <p>Tabla: {@code DETALLEPEDIDO}</p>
 */
@Entity
@Table(name = "DETALLEPEDIDO")
public class DetallePedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetallePedido")
    private Integer idDetallePedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPedido", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto", nullable = false)
    private Producto producto;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    /** Precio del producto al momento de confirmar. No se vuelve a leer. */
    @Column(name = "precioUnitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    /** cantidad x precioUnitario. */
    @Column(name = "subTotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subTotal;

    public DetallePedido() {
    }

    public DetallePedido(Producto producto, Integer cantidad, BigDecimal precioUnitario,
                         BigDecimal subTotal) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subTotal = subTotal;
    }

    public Integer getIdDetallePedido() { return idDetallePedido; }
    public void setIdDetallePedido(Integer id) { this.idDetallePedido = id; }

    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }

    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }

    public BigDecimal getSubTotal() { return subTotal; }
    public void setSubTotal(BigDecimal subTotal) { this.subTotal = subTotal; }
}
