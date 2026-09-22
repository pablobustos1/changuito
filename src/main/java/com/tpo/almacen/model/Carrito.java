package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Carrito de compras de un usuario.
 *
 * <p>Es transitorio y reutilizable: al confirmarse un pedido no se borra, se
 * vacian sus lineas para que el usuario lo siga usando en compras futuras
 * (CONTEXTO_NEGOCIO.md §6). El historial de compras reales vive en Pedido.</p>
 *
 * <p><b>El carrito no reserva stock.</b> Agregar un producto no descuenta nada:
 * la validacion ocurre recien al confirmar (CONTEXTO_NEGOCIO.md §3.3). Si
 * reservara, dos clientes mirando el mismo producto sin intencion real de
 * comprar bloquearian mercaderia.</p>
 *
 * <p>Sobre la cardinalidad: DISENO.md §3 la anota como {@code Carrito[1] ->
 * Usuario[1]}, pero la entidad esta definida con {@code @ManyToOne} y la tabla
 * no tiene UNIQUE sobre idUsuario. Se respeta el {@code @ManyToOne}; la regla
 * "un carrito activo por usuario" la garantiza CarritoService.</p>
 *
 * <p>Tabla: {@code CARRITO}</p>
 */
@Entity
@Table(name = "CARRITO")
public class Carrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCarrito")
    private Integer idCarrito;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    /** Suma de los subtotales de las lineas. Lo recalcula CarritoService. */
    @Column(name = "sumaTotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal sumaTotal = BigDecimal.ZERO;

    /**
     * Lineas del carrito.
     *
     * <p>Es una COMPOSICION (rombo negro en DISENO.md §3): el detalle no existe
     * sin el carrito. Eso se traduce en dos configuraciones:</p>
     * <ul>
     *   <li>{@code cascade = ALL} — persistir o borrar el carrito hace lo mismo
     *       con sus lineas, sin guardarlas una por una.</li>
     *   <li>{@code orphanRemoval = true} — sacar una linea de esta lista la
     *       borra de la base. Sin esto quedaria huerfana apuntando a un carrito
     *       que ya no la referencia.</li>
     * </ul>
     *
     * <p>{@code mappedBy} indica que el dueno de la relacion es
     * DetalleCarrito.carrito: ahi esta la clave foranea. Este lado es el
     * inverso y no genera columna.</p>
     */
    @OneToMany(mappedBy = "carrito", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleCarrito> detalles = new ArrayList<>();

    public Carrito() {
    }

    public Carrito(Usuario usuario) {
        this.usuario = usuario;
        this.sumaTotal = BigDecimal.ZERO;
    }

    /**
     * Agrega una linea manteniendo los dos extremos de la relacion
     * sincronizados. Si solo se hiciera {@code detalles.add(...)}, la linea
     * quedaria sin carrito asignado y el INSERT fallaria por la clave foranea.
     */
    public void agregarDetalle(DetalleCarrito detalle) {
        detalles.add(detalle);
        detalle.setCarrito(this);
    }

    /** Quita una linea. Con orphanRemoval activo, esto la borra de la base. */
    public void quitarDetalle(DetalleCarrito detalle) {
        detalles.remove(detalle);
        detalle.setCarrito(null);
    }

    /** Vacia el carrito tras confirmar un pedido (CONTEXTO_NEGOCIO.md §6). */
    public void vaciar() {
        detalles.forEach(d -> d.setCarrito(null));
        detalles.clear();
        sumaTotal = BigDecimal.ZERO;
    }

    public Integer getIdCarrito() { return idCarrito; }
    public void setIdCarrito(Integer idCarrito) { this.idCarrito = idCarrito; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public BigDecimal getSumaTotal() { return sumaTotal; }
    public void setSumaTotal(BigDecimal sumaTotal) { this.sumaTotal = sumaTotal; }

    public List<DetalleCarrito> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleCarrito> detalles) { this.detalles = detalles; }
}
