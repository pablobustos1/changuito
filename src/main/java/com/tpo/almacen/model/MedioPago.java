package com.tpo.almacen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Medio de pago con el que se puede abonar un pedido.
 *
 * <p>El cliente lo elige al confirmar la compra (CONTEXTO_NEGOCIO.md §3.5) y
 * queda registrado en el Pedido como parte del comprobante.</p>
 *
 * <p>Esta entidad guarda el <em>dato</em> del medio de pago; el
 * <em>algoritmo</em> de cobro vive aparte, en las implementaciones de
 * {@code IEstrategiaPago} (DISENO.md §5.3, patron Strategy). El campo
 * {@code tipo} es lo que permite a {@code ProcesadorPago} elegir la estrategia
 * concreta sin que PedidoService conozca ninguna de ellas.</p>
 *
 * <p>Separarlos es lo que hace que agregar un medio de pago nuevo sea insertar
 * una fila y sumar una clase, sin tocar el codigo existente (OCP).</p>
 *
 * <p>Tabla: {@code MEDIOPAGO}</p>
 */
@Entity
@Table(name = "MEDIOPAGO")
public class MedioPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMedioPago")
    private Integer idMedioPago;

    /** Denominacion del medio de pago. Determina que estrategia de cobro se aplica. */
    @Column(name = "tipo", nullable = false, length = 50)
    private String tipo;

    /** Descripcion complementaria (banco, cantidad de cuotas, aclaraciones). */
    @Column(name = "detalle", nullable = false, length = 200)
    private String detalle;

    public MedioPago() {
    }

    public MedioPago(String tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public Integer getIdMedioPago() {
        return idMedioPago;
    }

    public void setIdMedioPago(Integer idMedioPago) {
        this.idMedioPago = idMedioPago;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }
}
