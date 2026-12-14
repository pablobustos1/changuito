package com.tpo.almacen.service;

import com.tpo.almacen.config.CargaInicial;
import com.tpo.almacen.dto.PedidoDTO;
import com.tpo.almacen.dto.request.ConfirmarPedidoRequest;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.exception.StockInsuficienteException;
import com.tpo.almacen.model.*;
import com.tpo.almacen.repository.CarritoRepository;
import com.tpo.almacen.repository.MedioPagoRepository;
import com.tpo.almacen.repository.PedidoRepository;
import com.tpo.almacen.security.ContextoAutenticacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Confirmacion de compras e historial de pedidos.
 *
 * <p>Es el nucleo del sistema: donde el carrito deja de ser una intencion y se
 * convierte en un comprobante, el stock baja y queda registrado por que.</p>
 */
@Service
public class PedidoService {

    /**
     * Estado con el que nace un pedido en esta entrega.
     *
     * <p>Sin seleccion de medio de pago, la confirmacion implica el pago: el
     * pedido queda pagado en el mismo acto. Cuando se incorpore el cobro real,
     * este estado pasara a depender del resultado del pago.</p>
     */
    public static final String ESTADO_PAGADO = "pagado";

    private final PedidoRepository pedidoRepository;
    private final CarritoRepository carritoRepository;
    private final MedioPagoRepository medioPagoRepository;
    private final CarritoService carritoService;
    private final ProductoService productoService;
    private final MovimientoStockService movimientoStockService;
    private final PedidoFactory pedidoFactory;

    public PedidoService(PedidoRepository pedidoRepository,
                         CarritoRepository carritoRepository,
                         MedioPagoRepository medioPagoRepository,
                         CarritoService carritoService,
                         ProductoService productoService,
                         MovimientoStockService movimientoStockService,
                         PedidoFactory pedidoFactory) {
        this.pedidoRepository = pedidoRepository;
        this.carritoRepository = carritoRepository;
        this.medioPagoRepository = medioPagoRepository;
        this.carritoService = carritoService;
        this.productoService = productoService;
        this.movimientoStockService = movimientoStockService;
        this.pedidoFactory = pedidoFactory;
    }

    /**
     * Confirma el carrito de un usuario y genera el pedido.
     *
     * <p>Toda la operacion corre en <b>una sola transaccion</b>. No puede quedar
     * un pedido creado con el stock sin descontar, ni el stock descontado sin
     * comprobante que lo justifique: o pasan las siete cosas, o no pasa
     * ninguna.</p>
     *
     * <p>La secuencia es:</p>
     * <ol>
     *   <li>Verificar que el carrito exista y tenga lineas.</li>
     *   <li><b>Validar el stock de todas las lineas antes de tocar nada.</b></li>
     *   <li>Armar el pedido con {@link PedidoFactory}, congelando precios.</li>
     *   <li>Marcarlo como pagado y persistirlo.</li>
     *   <li>Descontar el stock de cada producto.</li>
     *   <li>Registrar un MovimientoStock de salida por linea.</li>
     *   <li>Vaciar el carrito.</li>
     * </ol>
     *
     * <p>El paso 2 podria parecer redundante: si el 5 falla, la transaccion
     * revierte igual. Pero validar todo primero cambia el mensaje de error. Sin
     * ese recorrido previo, un carrito con tres productos donde falla el tercero
     * habria descontado los dos primeros antes de darse cuenta, y aunque la base
     * lo deshaga, el error reportado seria el de un estado intermedio. Validar
     * de entrada permite decir exactamente que producto falta y cuanto.</p>
     */
    @Transactional
    public PedidoDTO confirmar(Integer idUsuario, ConfirmarPedidoRequest datos) {
        Carrito carrito = carritoService.buscarEntidad(idUsuario);

        // Segunda barrera: CarritoService.agregarProducto ya corta esto antes,
        // asi que en los hechos el carrito de un Administrador nunca tiene
        // lineas. Repetirlo aca da un mensaje claro en vez de "carrito vacio"
        // si de algun modo se llega igual.
        carritoService.exigirNoSerAdministrador(carrito.getUsuario());

        if (carrito.getDetalles().isEmpty()) {
            throw new ReglaNegocioException("El carrito esta vacio, no hay nada que confirmar");
        }

        validarDisponibilidadDeTodoElCarrito(carrito);

        MedioPago medioPago = medioPagoRepository
                .findByTipoIgnoreCase(CargaInicial.MEDIO_PAGO_PREDETERMINADO)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el medio de pago '"
                                + CargaInicial.MEDIO_PAGO_PREDETERMINADO
                                + "'. Deberia haberlo creado CargaInicial al arrancar."));

        Pedido pedido = pedidoFactory.crearDesdeCarrito(carrito, datos.direccion(), medioPago);
        pedido.setEstado(ESTADO_PAGADO);
        Pedido guardado = pedidoRepository.save(pedido);

        for (DetallePedido linea : guardado.getDetalles()) {
            Producto producto = linea.getProducto();

            // descontarStock vive en ProductoService: ademas de restar, despublica
            // el producto si llega a cero. Esa regla no se repite aca.
            productoService.descontarStock(producto, linea.getCantidad());

            movimientoStockService.registrarSalida(producto, linea.getCantidad(),
                    "Venta - pedido #" + guardado.getIdPedido());
        }

        // El carrito se vacia, no se borra: el usuario lo reutiliza.
        carrito.vaciar();
        carritoRepository.save(carrito);

        return PedidoDTO.desdeEntidad(guardado);
    }

    /**
     * Recorre todas las lineas antes de modificar nada.
     *
     * <p>Corta en la primera que falle, con el nombre del producto y los numeros
     * concretos. Implementa la regla "stock nunca negativo" de
     * CONTEXTO_NEGOCIO.md §6, que exige validar antes de descontar.</p>
     */
    private void validarDisponibilidadDeTodoElCarrito(Carrito carrito) {
        for (DetalleCarrito linea : carrito.getDetalles()) {
            Producto producto = linea.getProducto();

            if (!Boolean.TRUE.equals(producto.getDisponible())) {
                throw new ReglaNegocioException(
                        "El producto '" + producto.getNombre() + "' ya no esta disponible. "
                                + "Quitalo del carrito para poder confirmar.");
            }

            int stock = producto.getStockActual() != null ? producto.getStockActual() : 0;
            if (linea.getCantidad() > stock) {
                throw new StockInsuficienteException(
                        producto.getNombre(), linea.getCantidad(), stock);
            }
        }
    }

    /**
     * Historial de compras del usuario, del mas reciente al mas viejo.
     *
     * <p>Se arma sobre Pedido y no sobre Carrito: el carrito es transitorio y se
     * reutiliza, mientras que cada pedido es un comprobante inmutable
     * (CONTEXTO_NEGOCIO.md §3.7).</p>
     */
    @Transactional(readOnly = true)
    public List<PedidoDTO> historial(Integer idUsuario) {
        return pedidoRepository.findByUsuario_IdUsuarioOrderByFechaDesc(idUsuario).stream()
                .map(PedidoDTO::desdeEntidad)
                .toList();
    }

    /**
     * No hay {@code idUsuario} en esta ruta para verificar antes de consultar
     * (a diferencia de {@code CarritoController}): por eso el pedido se carga
     * primero y la propiedad se verifica despues, con el {@code idUsuario}
     * que ya trae el comprobante. Pedir el pedido de otra cuenta por id
     * directo responde 403, no 404: el recurso existe, solo que no es suyo.
     */
    @Transactional(readOnly = true)
    public PedidoDTO obtener(Integer idPedido) {
        PedidoDTO pedido = PedidoDTO.desdeEntidad(pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido", idPedido)));
        ContextoAutenticacion.exigirPropioOAdministrador(pedido.idUsuario());
        return pedido;
    }

    @Transactional(readOnly = true)
    public List<PedidoDTO> listarTodos() {
        return pedidoRepository.findAllByOrderByFechaDesc().stream().map(PedidoDTO::desdeEntidad).toList();
    }
}
