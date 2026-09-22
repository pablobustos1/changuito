package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Registro de auditoria de cada entrada y salida de stock.
 *
 * <p>Ninguna operacion modifica {@code Producto.stockActual} sin dejar aca su
 * rastro: una salida por cada linea de un pedido confirmado, una entrada por
 * cada linea de un PedidoProveedor recibido (CONTEXTO_NEGOCIO.md §5).</p>
 *
 * <p>Sin esta tabla, el stock seria un numero sin historia: se podria ver
 * cuanto hay, pero no como se llego a ese valor ni quien lo movio. Es lo que
 * permite al administrador auditar el inventario (CONTEXTO_NEGOCIO.md §4).</p>
 *
 * <p>Tabla: {@code MOVIMIENTOSTOCK}</p>
 */
@Entity
@Table(name = "MOVIMIENTOSTOCK")
public class MovimientoStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMovimiento")
    private Integer idMovimiento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto", nullable = false)
    private Producto producto;

    /** Motivo del movimiento. Unica columna del esquema que admite NULL. */
    @Column(name = "detalle", length = 255)
    private String detalle;

    /**
     * Momento del movimiento.
     *
     * <p>La columna tiene DEFAULT CURRENT_TIMESTAMP, pero ese default solo
     * actua si la columna no aparece en el INSERT, y Hibernate siempre la
     * incluye. Por eso el valor se asigna aca: de lo contrario intentaria
     * insertar NULL en una columna NOT NULL.</p>
     */
    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    /** "entrada" o "salida". */
    @Column(name = "tipo", nullable = false, length = 50)
    private String tipo;

    /** Unidades movidas. Siempre positivo; el sentido lo da {@code tipo}. */
    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    public MovimientoStock() {
    }

    public MovimientoStock(Producto producto, String tipo, Integer cantidad, String detalle) {
        this.producto = producto;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.detalle = detalle;
        this.fecha = LocalDateTime.now();
    }

    public Integer getIdMovimiento() { return idMovimiento; }
    public void setIdMovimiento(Integer idMovimiento) { this.idMovimiento = idMovimiento; }

    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
}
