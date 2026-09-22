package com.tpo.almacen.service;

import com.tpo.almacen.model.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Patron <b>Factory</b>: construye un {@link Pedido} a partir de un
 * {@link Carrito}.
 *
 * <p>Armar un pedido no es instanciar un objeto y listo. Hay que recorrer cada
 * linea del carrito, crear su contraparte en el pedido, <b>congelar el precio
 * unitario</b> del producto en ese instante, recalcular cada subtotal y sumar el
 * total. Es logica de creacion no trivial, y por eso vive en su propia clase en
 * vez de engordar PedidoService (GRASP Creator).</p>
 *
 * <h2>Lo que hace y lo que no</h2>
 * <p>La factory construye la <b>estructura</b> del pedido: sus lineas, sus
 * precios y su total. No decide su {@code estado} ni valida stock — eso es
 * politica de negocio y queda en PedidoService. Asi la firma coincide con la que
 * define DISENO.md §5.4 y la clase tiene una sola responsabilidad.</p>
 *
 * <h2>El precio congelado</h2>
 * <p>Cada {@link DetallePedido} guarda su propio {@code precioUnitario},
 * copiado del producto en el momento de confirmar. Si manana el almacen cambia
 * el precio, este comprobante sigue diciendo lo que el cliente pago
 * (CONTEXTO_NEGOCIO.md §6). Es la diferencia de fondo con el carrito, que
 * siempre lee el precio vigente.</p>
 */
@Component
public class PedidoFactory {

    /**
     * Construye el pedido copiando las lineas del carrito.
     *
     * <p>El pedido vuelve <b>sin estado asignado</b>: lo pone quien lo llama.
     * No se persiste nada aca; devolver el objeto armado y que el Service
     * decida cuando guardarlo mantiene la transaccion bajo su control.</p>
     *
     * @param carrito    carrito con las lineas a convertir
     * @param direccion  direccion de envio, copiada al comprobante
     * @param medioPago  medio de pago con el que se abona
     * @return el pedido armado, con sus lineas y su total, todavia sin persistir
     */
    public Pedido crearDesdeCarrito(Carrito carrito, String direccion, MedioPago medioPago) {
        Pedido pedido = new Pedido(carrito.getUsuario(), null, direccion, medioPago);

        BigDecimal total = BigDecimal.ZERO;

        for (DetalleCarrito lineaCarrito : carrito.getDetalles()) {
            Producto producto = lineaCarrito.getProducto();
            int cantidad = lineaCarrito.getCantidad();

            // Aca ocurre el congelamiento: se copia el precio, no se referencia.
            BigDecimal precioUnitario = producto.getPrecio();
            BigDecimal subTotal = precioUnitario
                    .multiply(BigDecimal.valueOf(cantidad))
                    .setScale(2, RoundingMode.HALF_UP);

            pedido.agregarDetalle(
                    new DetallePedido(producto, cantidad, precioUnitario, subTotal));

            total = total.add(subTotal);
        }

        pedido.setTotal(total.setScale(2, RoundingMode.HALF_UP));
        return pedido;
    }
}
