package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Compra confirmada. Es un comprobante.
 *
 * <p>Se crea unicamente al confirmar un Carrito, a traves de PedidoFactory
 * (DISENO.md §4): no hay un endpoint que permita fabricar uno a mano.</p>
 *
 * <p><b>Un pedido confirmado no se edita ni se borra</b>
 * (CONTEXTO_NEGOCIO.md §6). Lo unico que cambia es su {@code estado}. Por eso
 * sus lineas congelan el precio: si el almacen sube el precio de un producto
 * manana, este comprobante tiene que seguir diciendo lo que el cliente pago
 * hoy.</p>
 *
 * <p>Tabla: {@code PEDIDO}</p>
 */
@Entity
@Table(name = "PEDIDO")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idPedido")
    private Integer idPedido;

    /** Sobre esta relacion se arma el historial de compras del cliente. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    /** Asignada en Java y no por el DEFAULT de la columna: Hibernate siempre
     *  incluye la columna en el INSERT, con lo cual el default nunca actuaria. */
    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    /** Estado del comprobante. Lo unico mutable del pedido. */
    @Column(name = "estado", nullable = false, length = 50)
    private String estado;

    /** Direccion de envio, copiada al confirmar. */
    @Column(name = "direccion", nullable = false, length = 255)
    private String direccion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idMedioPago", nullable = false)
    private MedioPago medioPago;

    /** Suma de los subtotales de las lineas, calculada por PedidoFactory. */
    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    /**
     * Lineas del pedido. Composicion: el detalle no existe sin el pedido.
     *
     * <p>DISENO.md §3 marca la cardinalidad {@code Pedido[1] ->
     * DetallePedido[1..*]}: un pedido tiene al menos una linea. Esa regla la
     * valida PedidoService antes de crearlo, porque la base no puede exigir un
     * minimo de filas relacionadas.</p>
     */
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetallePedido> detalles = new ArrayList<>();

    public Pedido() {
    }

    public Pedido(Usuario usuario, String estado, String direccion, MedioPago medioPago) {
        this.usuario = usuario;
        this.estado = estado;
        this.direccion = direccion;
        this.medioPago = medioPago;
        this.fecha = LocalDateTime.now();
        this.total = BigDecimal.ZERO;
    }

    /** Agrega una linea manteniendo sincronizados los dos lados de la relacion. */
    public void agregarDetalle(DetallePedido detalle) {
        detalles.add(detalle);
        detalle.setPedido(this);
    }

    public Integer getIdPedido() { return idPedido; }
    public void setIdPedido(Integer idPedido) { this.idPedido = idPedido; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public MedioPago getMedioPago() { return medioPago; }
    public void setMedioPago(MedioPago medioPago) { this.medioPago = medioPago; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public List<DetallePedido> getDetalles() { return detalles; }
    public void setDetalles(List<DetallePedido> detalles) { this.detalles = detalles; }
}
