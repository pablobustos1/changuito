package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Producto del catalogo.
 *
 * <p>Es la entidad central del sistema: la ve el cliente en el catalogo, se
 * agrega al carrito, se descuenta al confirmar un pedido y se repone al recibir
 * mercaderia de un proveedor.</p>
 *
 * <p>Reglas de DISENO.md §4 que condicionan este modelo:</p>
 * <ul>
 *   <li>{@code stockActual} nunca se edita desde un endpoint de Update. Solo
 *       cambia por eventos de negocio: venta confirmada o reposicion. Por eso su
 *       setter existe pero lo usa ProductoService, no el Controller.</li>
 *   <li>El Delete es baja logica: se pone {@code disponible} en false, no se
 *       borra la fila. Un producto borrado fisicamente dejaria huerfanos los
 *       DetallePedido de pedidos ya confirmados, que son comprobantes.</li>
 * </ul>
 *
 * <p>Tabla: {@code PRODUCTO}</p>
 */
@Entity
@Table(name = "PRODUCTO")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idProducto")
    private Integer idProducto;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "detalle", nullable = false, length = 200)
    private String detalle;

    /**
     * Precio de venta actual.
     *
     * <p>{@code BigDecimal} y no {@code double}: la columna es DECIMAL(10,2) y
     * el punto flotante binario no representa exactamente valores decimales
     * (0.1 + 0.2 no da 0.3). Con plata eso se acumula en errores de centavos.</p>
     *
     * <p>Este precio es el vigente. El que se cobro en una compra queda
     * congelado en DetallePedido.precioUnitario (CONTEXTO_NEGOCIO.md §6).</p>
     */
    @Column(name = "precio", nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    /** Unidades en deposito. Solo cambia al confirmarse una venta o al reponer. */
    @Column(name = "stockActual", nullable = false)
    private Integer stockActual = 0;

    /**
     * Si el producto se puede comprar.
     *
     * <p>Se pone en false por dos caminos distintos: la baja logica que hace el
     * administrador (DISENO.md §4) y ProductoService.descontarStock, cuando el
     * stock llega a cero (CONTEXTO_NEGOCIO.md §5).</p>
     */
    @Column(name = "disponible", nullable = false)
    private Boolean disponible = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCategoria", nullable = false)
    private Categoria categoria;

    /**
     * Ruta o URL de la foto del producto, o {@code null} si no tiene una
     * cargada. No es un archivo que maneje esta entidad: cuando empieza con
     * {@code /}, el frontend la arma contra la URL del backend (que sirve
     * {@code src/main/resources/static} en esa ruta); si es una URL completa,
     * se usa tal cual.
     */
    @Column(name = "imagen", length = 255)
    private String imagen;

    public Producto() {
    }

    public Producto(String nombre, String detalle, BigDecimal precio,
                    Integer stockActual, Categoria categoria) {
        this.nombre = nombre;
        this.detalle = detalle;
        this.precio = precio;
        this.stockActual = stockActual;
        this.categoria = categoria;
        this.disponible = true;
    }

    public Integer getIdProducto() { return idProducto; }
    public void setIdProducto(Integer idProducto) { this.idProducto = idProducto; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }

    public Integer getStockActual() { return stockActual; }
    public void setStockActual(Integer stockActual) { this.stockActual = stockActual; }

    public Boolean getDisponible() { return disponible; }
    public void setDisponible(Boolean disponible) { this.disponible = disponible; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
}
