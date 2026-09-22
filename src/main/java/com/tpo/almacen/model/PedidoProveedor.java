package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Orden de compra a un proveedor. Es la contraparte del Pedido: donde aquel
 * saca mercaderia del deposito, este la trae.
 *
 * <p>La genera el administrador cuando el stock de un producto esta bajo o
 * llego a cero (CONTEXTO_NEGOCIO.md §4). Cuando la mercaderia llega
 * fisicamente, marca el pedido como "recibido", y ese cambio de estado dispara
 * el EventoPedidoProveedorRecibido que repone el stock automaticamente.</p>
 *
 * <p>Ese es el cierre del ciclo integrador: venta -> stock en cero -> alerta ->
 * orden de compra -> recepcion -> stock repuesto, sin que ninguna clase le
 * pregunte directamente a otra si algo paso.</p>
 *
 * <p>Tabla: {@code PEDIDOPROVEEDOR}</p>
 */
@Entity
@Table(name = "PEDIDOPROVEEDOR")
public class PedidoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idPedidoProveedor")
    private Integer idPedidoProveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProveedor", nullable = false)
    private Proveedor proveedor;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    /** Su paso a "recibido" es lo que dispara la reposicion de stock. */
    @Column(name = "estado", nullable = false, length = 50)
    private String estado;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    /** Composicion: las lineas no existen sin la orden de compra. */
    @OneToMany(mappedBy = "pedidoProveedor", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetallePedidoProveedor> detalles = new ArrayList<>();

    public PedidoProveedor() {
    }

    public PedidoProveedor(Proveedor proveedor, String estado) {
        this.proveedor = proveedor;
        this.estado = estado;
        this.fecha = LocalDateTime.now();
        this.total = BigDecimal.ZERO;
    }

    public void agregarDetalle(DetallePedidoProveedor detalle) {
        detalles.add(detalle);
        detalle.setPedidoProveedor(this);
    }

    public Integer getIdPedidoProveedor() { return idPedidoProveedor; }
    public void setIdPedidoProveedor(Integer id) { this.idPedidoProveedor = id; }

    public Proveedor getProveedor() { return proveedor; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public List<DetallePedidoProveedor> getDetalles() { return detalles; }
    public void setDetalles(List<DetallePedidoProveedor> detalles) { this.detalles = detalles; }
}
