package com.tpo.almacen.service;

import com.tpo.almacen.config.CargaInicial;
import com.tpo.almacen.dto.CarritoDTO;
import com.tpo.almacen.dto.request.ActualizarCantidadRequest;
import com.tpo.almacen.dto.request.AgregarAlCarritoRequest;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.exception.StockInsuficienteException;
import com.tpo.almacen.model.Carrito;
import com.tpo.almacen.model.DetalleCarrito;
import com.tpo.almacen.model.Producto;
import com.tpo.almacen.model.Usuario;
import com.tpo.almacen.repository.CarritoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Logica de negocio del carrito de compras.
 *
 * <h2>El carrito no reserva stock</h2>
 * <p>Agregar un producto no descuenta nada (CONTEXTO_NEGOCIO.md §3.3). Se
 * valida que haya stock suficiente <em>en ese momento</em> para avisar temprano,
 * pero es informativo: entre que alguien agrega algo y confirma, otro cliente
 * pudo llevarse las ultimas unidades. La validacion que decide es la de
 * PedidoService al confirmar.</p>
 *
 * <p>Si el carrito reservara, dos personas mirando el mismo producto sin
 * intencion real de comprar bloquearian mercaderia.</p>
 *
 * <h2>Un carrito activo por usuario</h2>
 * <p>CONTEXTO_NEGOCIO.md §6. La tabla no tiene UNIQUE sobre idUsuario, asi que
 * la invariante la sostiene este Service: siempre reutiliza el carrito
 * existente, y al confirmar lo vacia en vez de borrarlo.</p>
 */
@Service
public class CarritoService {

    private final CarritoRepository carritoRepository;
    private final UsuarioService usuarioService;
    private final ProductoService productoService;

    public CarritoService(CarritoRepository carritoRepository,
                          UsuarioService usuarioService,
                          ProductoService productoService) {
        this.carritoRepository = carritoRepository;
        this.usuarioService = usuarioService;
        this.productoService = productoService;
    }

    // ------------------------------------------------------------- CONSULTA

    /**
     * Devuelve el carrito del usuario.
     *
     * <p>Si todavia no tiene uno, devuelve un carrito vacio <b>sin
     * persistirlo</b>: una consulta no deberia crear filas. El carrito real se
     * crea recien cuando se agrega el primer producto.</p>
     */
    @Transactional(readOnly = true)
    public CarritoDTO ver(Integer idUsuario) {
        Usuario usuario = usuarioService.buscarEntidad(idUsuario);
        return carritoRepository.findByUsuario_IdUsuario(idUsuario)
                .map(CarritoDTO::desdeEntidad)
                .orElseGet(() -> CarritoDTO.desdeEntidad(new Carrito(usuario)));
    }

    /** Devuelve la entidad. Para uso de PedidoService al confirmar la compra. */
    @Transactional(readOnly = true)
    public Carrito buscarEntidad(Integer idUsuario) {
        return carritoRepository.findByUsuario_IdUsuario(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El usuario " + idUsuario + " no tiene un carrito"));
    }

    // ------------------------------------------------------------ OPERACIONES

    /**
     * Agrega un producto, o le suma cantidad si ya estaba.
     *
     * <p>Agregar dos veces lo mismo no crea una segunda linea: suma sobre la
     * existente. Un carrito con el mismo producto repetido en dos renglones
     * seria confuso y complicaria el calculo del total.</p>
     *
     * <p>El control de stock se hace sobre la cantidad <b>acumulada</b>, no
     * sobre la que se agrega ahora: agregar 3 y despues 3 mas de un producto con
     * 5 unidades tiene que fallar, aunque cada pedido por separado entre.</p>
     */
    @Transactional
    public CarritoDTO agregarProducto(Integer idUsuario, AgregarAlCarritoRequest datos) {
        Carrito carrito = obtenerOCrear(idUsuario);
        Producto producto = productoService.buscarEntidad(datos.idProducto());

        if (!Boolean.TRUE.equals(producto.getDisponible())) {
            throw new ReglaNegocioException(
                    "El producto '" + producto.getNombre() + "' no esta disponible");
        }

        DetalleCarrito linea = buscarLinea(carrito, datos.idProducto());
        int cantidadFinal = (linea == null ? 0 : linea.getCantidad()) + datos.cantidad();

        validarStock(producto, cantidadFinal);

        if (linea == null) {
            linea = new DetalleCarrito(producto, cantidadFinal, BigDecimal.ZERO);
            carrito.agregarDetalle(linea);
        } else {
            linea.setCantidad(cantidadFinal);
        }

        recalcular(carrito);
        return CarritoDTO.desdeEntidad(carritoRepository.save(carrito));
    }

    /**
     * Fija la cantidad de una linea ya existente.
     *
     * <p>A diferencia de {@link #agregarProducto}, esto <b>reemplaza</b> la
     * cantidad en lugar de sumarla. Son dos operaciones distintas: "agregame 2
     * mas" y "quiero 2 en total".</p>
     */
    @Transactional
    public CarritoDTO actualizarCantidad(Integer idUsuario, Integer idProducto,
                                         ActualizarCantidadRequest datos) {
        Carrito carrito = buscarEntidad(idUsuario);
        DetalleCarrito linea = exigirLinea(carrito, idProducto);

        validarStock(linea.getProducto(), datos.cantidad());

        linea.setCantidad(datos.cantidad());
        recalcular(carrito);
        return CarritoDTO.desdeEntidad(carritoRepository.save(carrito));
    }

    /**
     * Saca una linea del carrito.
     *
     * <p>El {@code orphanRemoval} de la composicion borra la fila de
     * DETALLECARRITO al quitarla de la coleccion; no hace falta borrarla a mano
     * por el repository.</p>
     */
    @Transactional
    public CarritoDTO quitarProducto(Integer idUsuario, Integer idProducto) {
        Carrito carrito = buscarEntidad(idUsuario);
        DetalleCarrito linea = exigirLinea(carrito, idProducto);

        carrito.quitarDetalle(linea);
        recalcular(carrito);
        return CarritoDTO.desdeEntidad(carritoRepository.save(carrito));
    }

    /**
     * Vacia el carrito conservando la entidad.
     *
     * <p>No se borra el carrito, se limpian sus lineas
     * (CONTEXTO_NEGOCIO.md §6): el usuario lo va a volver a usar en la proxima
     * compra, y borrar y recrear la fila cada vez no aporta nada.</p>
     */
    @Transactional
    public void vaciar(Integer idUsuario) {
        Carrito carrito = buscarEntidad(idUsuario);
        carrito.vaciar();
        carritoRepository.save(carrito);
    }

    // ---------------------------------------------------------------- APOYO

    /**
     * Un Administrador gestiona el catalogo, no compra (CONTEXTO_NEGOCIO.md
     * §2). Se corta aca, en el primer paso real de armar una compra: sin
     * esto, ninguna linea llegaria nunca al carrito de una cuenta
     * Administrador. Paquete-visible porque {@link PedidoService} la usa
     * tambien, como segunda barrera antes de confirmar.
     */
    void exigirNoSerAdministrador(Usuario usuario) {
        if (CargaInicial.ROL_ADMINISTRADOR.equalsIgnoreCase(usuario.getRol().getTipo())) {
            throw new ReglaNegocioException(
                    "Los administradores no pueden comprar. Iniciá sesión con una cuenta de Cliente.");
        }
    }

    /**
     * Reutiliza el carrito del usuario, o crea el primero.
     *
     * <p>La verificacion va antes de crear nada: si no, una cuenta
     * Administrador terminaria con un carrito vacio en la base aunque la
     * linea nunca llegue a agregarse.</p>
     */
    private Carrito obtenerOCrear(Integer idUsuario) {
        Usuario usuario = usuarioService.buscarEntidad(idUsuario);
        exigirNoSerAdministrador(usuario);
        return carritoRepository.findByUsuario_IdUsuario(idUsuario)
                .orElseGet(() -> carritoRepository.save(new Carrito(usuario)));
    }

    private DetalleCarrito buscarLinea(Carrito carrito, Integer idProducto) {
        return carrito.getDetalles().stream()
                .filter(d -> d.getProducto().getIdProducto().equals(idProducto))
                .findFirst()
                .orElse(null);
    }

    private DetalleCarrito exigirLinea(Carrito carrito, Integer idProducto) {
        DetalleCarrito linea = buscarLinea(carrito, idProducto);
        if (linea == null) {
            throw new RecursoNoEncontradoException(
                    "El producto " + idProducto + " no esta en el carrito");
        }
        return linea;
    }

    private void validarStock(Producto producto, int cantidad) {
        int disponible = producto.getStockActual() != null ? producto.getStockActual() : 0;
        if (cantidad > disponible) {
            throw new StockInsuficienteException(producto.getNombre(), cantidad, disponible);
        }
    }

    /**
     * Recalcula los subtotales y el total <b>desde cero</b>.
     *
     * <p>Nunca se suma ni se resta sobre el valor anterior. Acumular haria que
     * un error de redondeo, una vez introducido, quedara pegado para siempre;
     * recalcular desde las lineas hace que el total sea siempre consistente con
     * lo que el carrito contiene.</p>
     *
     * <p>Tambien es el momento en que se toma el precio vigente del producto: el
     * carrito no congela precios, a diferencia del pedido.</p>
     */
    private void recalcular(Carrito carrito) {
        BigDecimal total = BigDecimal.ZERO;

        for (DetalleCarrito linea : carrito.getDetalles()) {
            BigDecimal subTotal = linea.getProducto().getPrecio()
                    .multiply(BigDecimal.valueOf(linea.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            linea.setSubTotal(subTotal);
            total = total.add(subTotal);
        }

        carrito.setSumaTotal(total.setScale(2, RoundingMode.HALF_UP));
    }
}
