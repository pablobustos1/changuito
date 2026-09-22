package com.tpo.almacen.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Clase asociativa que resuelve la relacion N a N entre Producto y Proveedor.
 *
 * <p>Un producto puede tener varios proveedores y un proveedor abastece varios
 * productos. Esa relacion no se puede representar con una sola clave foranea, y
 * ademas tiene un atributo propio, {@code precioCompra}, que no pertenece ni al
 * producto ni al proveedor sino al vinculo entre ambos: el mismo producto puede
 * costar distinto segun quien lo provea.</p>
 *
 * <p>Por eso se modela como entidad con identidad propia y no con un
 * {@code @ManyToMany}: una tabla intermedia generada por el ORM no puede tener
 * columnas extra.</p>
 *
 * <p><b>Tabla: {@code PRODUCTOXPROVEEDOR}</b> — el nombre de la tabla en el
 * esquema no coincide con el de la clase que define DISENO.md §2, por eso el
 * {@code @Table} explicito.</p>
 */
@Entity
@Table(name = "PRODUCTOXPROVEEDOR")
public class ProductoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idProductoProveedor")
    private Integer idProductoProveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProveedor", nullable = false)
    private Proveedor proveedor;

    /** Lo que cuesta comprarle este producto a este proveedor. */
    @Column(name = "precioCompra", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioCompra;

    public ProductoProveedor() {
    }

    public ProductoProveedor(Producto producto, Proveedor proveedor, BigDecimal precioCompra) {
        this.producto = producto;
        this.proveedor = proveedor;
        this.precioCompra = precioCompra;
    }

    public Integer getIdProductoProveedor() { return idProductoProveedor; }
    public void setIdProductoProveedor(Integer id) { this.idProductoProveedor = id; }

    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }

    public Proveedor getProveedor() { return proveedor; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }

    public BigDecimal getPrecioCompra() { return precioCompra; }
    public void setPrecioCompra(BigDecimal precioCompra) { this.precioCompra = precioCompra; }
}
