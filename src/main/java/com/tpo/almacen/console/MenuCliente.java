package com.tpo.almacen.console;

import com.tpo.almacen.dto.*;
import com.tpo.almacen.dto.request.*;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.exception.StockInsuficienteException;
import com.tpo.almacen.model.Categoria;
import com.tpo.almacen.service.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Menu del cliente: catalogo, carrito y compra.
 *
 * <p>Cada opcion llama a un Service y muestra el resultado. Ninguna valida
 * reglas de negocio por su cuenta: si un producto no tiene stock, quien lo dice
 * es CarritoService, igual que se lo diria a la API REST.</p>
 *
 * <h2>Navegacion contextual</h2>
 * <p>Estando en el catalogo se puede agregar al carrito y pasar al carrito;
 * estando en el carrito se puede modificar, vaciar, confirmar o volver a
 * comprar. No hace falta regresar al menu principal entre accion y accion, que
 * es como funciona cualquier tienda real.</p>
 *
 * <h2>El cliente no ve el stock</h2>
 * <p>Las vistas de esta clase no muestran las unidades disponibles. Es
 * informacion de gestion, no de compra: al cliente le importa si puede llevar
 * lo que quiere, y de eso se entera al agregarlo o al confirmar. El stock lo ve
 * el administrador.</p>
 */
@Component
@Profile("consola")
public class MenuCliente {

    private final ConsolaIO io;
    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final CarritoService carritoService;
    private final PedidoService pedidoService;

    public MenuCliente(ConsolaIO io, ProductoService productoService,
                       CategoriaService categoriaService, CarritoService carritoService,
                       PedidoService pedidoService) {
        this.io = io;
        this.productoService = productoService;
        this.categoriaService = categoriaService;
        this.carritoService = carritoService;
        this.pedidoService = pedidoService;
    }

    public void mostrar(UsuarioDTO usuario) {
        boolean seguir = true;
        while (seguir) {
            io.titulo("Cliente - " + usuario.nombre() + " " + usuario.apellido());
            io.print("  1. Ver catalogo");
            io.print("  2. Ver catalogo por categoria");
            io.print("  3. Agregar un producto al carrito");
            io.print("  4. Ver mi carrito");
            io.print("  5. Cambiar cantidad de un producto del carrito");
            io.print("  6. Quitar un producto del carrito");
            io.print("  7. Vaciar el carrito");
            io.print("  8. Confirmar la compra");
            io.print("  9. Ver mis compras anteriores");
            io.print("  0. Cerrar sesion");
            io.separador();

            switch (io.leerEntero("Opcion", 0, 9)) {
                case 1 -> verCatalogo(usuario);
                case 2 -> verPorCategoria(usuario);
                case 3 -> ejecutar(() -> agregarAlCarrito(usuario,
                        productoService.listarCatalogo()));
                case 4 -> verCarrito(usuario);
                case 5 -> ejecutar(() -> cambiarCantidad(usuario));
                case 6 -> ejecutar(() -> quitarProducto(usuario));
                case 7 -> ejecutar(() -> vaciarCarrito(usuario));
                case 8 -> ejecutar(() -> confirmarCompra(usuario));
                case 9 -> ejecutar(() -> verHistorial(usuario));
                case 0 -> seguir = false;
                default -> { }
            }
        }
    }

    /**
     * Ejecuta una accion traduciendo las excepciones del dominio a un mensaje.
     *
     * <p>Es el equivalente en consola de {@code ManejadorGlobalErrores}: la
     * misma excepcion que la API convierte en un 409 se convierte aca en una
     * linea en pantalla.</p>
     *
     * <p>Se invoca en cada pantalla —menu, catalogo y carrito— y no solo en el
     * menu principal. Si se capturara unicamente arriba, un producto sin stock
     * expulsaria al cliente del catalogo en el que estaba navegando. El error se
     * muestra y se sigue donde se estaba.</p>
     */
    private void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (StockInsuficienteException e) {
            io.error(e.getMessage());
            io.aviso("Faltan " + e.getFaltante() + " unidades de '"
                    + e.getNombreProducto() + "'.");
            io.enter();
        } catch (RecursoNoEncontradoException | ReglaNegocioException e) {
            io.error(e.getMessage());
            io.enter();
        }
    }

    // ------------------------------------------------------------- CATALOGO

    /** Catalogo completo, con sus acciones al pie. */
    private void verCatalogo(UsuarioDTO usuario) {
        pantallaDeCatalogo(usuario, "Catalogo", productoService.listarCatalogo());
    }

    /** Elegir categoria y ver su catalogo, con las mismas acciones. */
    private void verPorCategoria(UsuarioDTO usuario) {
        io.titulo("Categorias");
        List<Categoria> categorias = categoriaService.listar();
        if (categorias.isEmpty()) {
            io.aviso("No hay categorias cargadas.");
            io.enter();
            return;
        }
        categorias.forEach(c -> io.printf("  [%d] %-15s %s",
                c.getIdCategoria(), c.getNombre(), c.getDetalle()));
        io.print("  [0] Volver");
        io.separador();

        int id = io.leerEntero("Id de categoria");
        if (id == 0) {
            return;
        }

        String nombre = categorias.stream()
                .filter(c -> c.getIdCategoria().equals(id))
                .map(Categoria::getNombre)
                .findFirst()
                .orElse("Categoria " + id);

        pantallaDeCatalogo(usuario, "Catalogo - " + nombre,
                productoService.listarCatalogoPorCategoria(id));
    }

    /**
     * Muestra un catalogo y se queda ahi ofreciendo que hacer con el.
     *
     * <p>La lista se recarga en cada vuelta: despues de agregar algo, si ese
     * producto se agoto deja de aparecer.</p>
     */
    private void pantallaDeCatalogo(UsuarioDTO usuario, String titulo, List<ProductoDTO> inicial) {
        List<ProductoDTO> productos = inicial;

        while (true) {
            io.titulo(titulo);
            imprimirProductos(productos);
            io.separador();
            io.print("  1. Agregar un producto al carrito");
            io.print("  2. Ir a mi carrito");
            io.print("  0. Volver al menu");
            io.separador();

            final List<ProductoDTO> visibles = productos;
            switch (io.leerEntero("Opcion", 0, 2)) {
                case 1 -> {
                    ejecutar(() -> agregarAlCarrito(usuario, visibles));
                    productos = productoService.listarCatalogo();
                }
                case 2 -> {
                    verCarrito(usuario);
                    productos = productoService.listarCatalogo();
                }
                default -> {
                    return;
                }
            }
        }
    }

    /**
     * Listado de productos sin la columna de stock.
     *
     * <p>El cliente no necesita saber cuantas unidades quedan para decidir una
     * compra, y mostrarlo expondria informacion de gestion del almacen.</p>
     */
    private void imprimirProductos(List<ProductoDTO> productos) {
        if (productos.isEmpty()) {
            io.aviso("No hay productos para mostrar.");
            return;
        }
        io.printf("  %-5s %-36s %14s  %s", "ID", "PRODUCTO", "PRECIO", "CATEGORIA");
        io.separador();
        for (ProductoDTO p : productos) {
            io.printf("  %-5d %-36s %14s  %s",
                    p.idProducto(), recortar(p.nombre(), 36), io.plata(p.precio()),
                    p.nombreCategoria());
        }
        io.printf("%n  %d producto(s)", productos.size());
    }

    // -------------------------------------------------------------- CARRITO

    /**
     * Agrega un producto al carrito.
     *
     * @param disponibles lista sobre la que elegir. Viene de quien llama para
     *        que, si se entro desde una categoria, se siga viendo esa y no el
     *        catalogo entero.
     */
    private void agregarAlCarrito(UsuarioDTO usuario, List<ProductoDTO> disponibles) {
        if (disponibles.isEmpty()) {
            io.aviso("No hay productos disponibles para agregar.");
            io.enter();
            return;
        }

        io.titulo("Agregar al carrito");
        imprimirProductos(disponibles);
        io.separador();
        io.print("  Escribi 0 para volver.");

        int idProducto = io.leerEntero("Id de producto");
        if (idProducto == 0) {
            return;
        }
        int cantidad = io.leerEntero("Cantidad");
        if (cantidad <= 0) {
            io.error("La cantidad debe ser al menos 1.");
            io.enter();
            return;
        }

        CarritoDTO carrito = carritoService.agregarProducto(
                usuario.idUsuario(), new AgregarAlCarritoRequest(idProducto, cantidad));

        io.exito("Producto agregado.");
        imprimirCarrito(carrito);
        io.enter();
    }

    /** Carrito con sus acciones al pie: la pantalla desde la que se opera. */
    private void verCarrito(UsuarioDTO usuario) {
        while (true) {
            CarritoDTO carrito = carritoService.ver(usuario.idUsuario());

            io.titulo("Mi carrito");
            imprimirCarrito(carrito);
            io.separador();

            if (carrito.detalles().isEmpty()) {
                io.print("  1. Ir al catalogo");
                io.print("  0. Volver al menu");
                io.separador();
                if (io.leerEntero("Opcion", 0, 1) == 1) {
                    pantallaDeCatalogo(usuario, "Catalogo", productoService.listarCatalogo());
                }
                return;
            }

            io.print("  1. Cambiar la cantidad de un producto");
            io.print("  2. Quitar un producto");
            io.print("  3. Vaciar el carrito");
            io.print("  4. Confirmar la compra");
            io.print("  5. Seguir comprando");
            io.print("  0. Volver al menu");
            io.separador();

            switch (io.leerEntero("Opcion", 0, 5)) {
                case 1 -> ejecutar(() -> cambiarCantidad(usuario));
                case 2 -> ejecutar(() -> quitarProducto(usuario));
                case 3 -> {
                    ejecutar(() -> vaciarCarrito(usuario));
                    return;
                }
                case 4 -> {
                    if (confirmarConManejoDeError(usuario)) {
                        return;
                    }
                }
                case 5 -> pantallaDeCatalogo(usuario, "Catalogo",
                        productoService.listarCatalogo());
                default -> {
                    return;
                }
            }
        }
    }

    private void imprimirCarrito(CarritoDTO carrito) {
        if (carrito.detalles().isEmpty()) {
            io.aviso("El carrito esta vacio.");
            return;
        }
        io.printf("  %-5s %-36s %7s %14s %14s", "ID", "PRODUCTO", "CANT", "PRECIO", "SUBTOTAL");
        io.separador();
        for (DetalleCarritoDTO d : carrito.detalles()) {
            io.printf("  %-5d %-36s %7d %14s %14s",
                    d.idProducto(), recortar(d.nombreProducto(), 36), d.cantidad(),
                    io.plata(d.precioActual()), io.plata(d.subTotal()));
        }
        io.separador();
        io.printf("  %-49s %6d items", "", carrito.cantidadItems());
        io.printf("  %-49s %15s", "TOTAL", io.plata(carrito.sumaTotal()));
    }

    private void cambiarCantidad(UsuarioDTO usuario) {
        CarritoDTO carrito = carritoService.ver(usuario.idUsuario());
        if (carrito.detalles().isEmpty()) {
            io.aviso("El carrito esta vacio.");
            io.enter();
            return;
        }

        io.titulo("Cambiar cantidad");
        imprimirCarrito(carrito);
        io.separador();
        io.print("  Escribi 0 para volver.");

        int idProducto = io.leerEntero("Id de producto");
        if (idProducto == 0) {
            return;
        }
        int cantidad = io.leerEntero("Nueva cantidad");
        if (cantidad <= 0) {
            io.error("La cantidad debe ser al menos 1. Para sacarlo, usa la opcion de quitar.");
            io.enter();
            return;
        }

        imprimirCarrito(carritoService.actualizarCantidad(
                usuario.idUsuario(), idProducto, new ActualizarCantidadRequest(cantidad)));
        io.exito("Cantidad actualizada.");
        io.enter();
    }

    private void quitarProducto(UsuarioDTO usuario) {
        CarritoDTO carrito = carritoService.ver(usuario.idUsuario());
        if (carrito.detalles().isEmpty()) {
            io.aviso("El carrito esta vacio.");
            io.enter();
            return;
        }

        io.titulo("Quitar del carrito");
        imprimirCarrito(carrito);
        io.separador();
        io.print("  Escribi 0 para volver.");

        int idProducto = io.leerEntero("Id de producto a quitar");
        if (idProducto == 0) {
            return;
        }

        imprimirCarrito(carritoService.quitarProducto(usuario.idUsuario(), idProducto));
        io.exito("Producto quitado.");
        io.enter();
    }

    private void vaciarCarrito(UsuarioDTO usuario) {
        CarritoDTO carrito = carritoService.ver(usuario.idUsuario());
        if (carrito.detalles().isEmpty()) {
            io.aviso("El carrito ya esta vacio.");
            io.enter();
            return;
        }

        io.titulo("Vaciar carrito");
        imprimirCarrito(carrito);
        io.separador();

        if (!io.confirmar("Seguro que querés vaciar el carrito?")) {
            io.aviso("Operacion cancelada.");
            io.enter();
            return;
        }
        carritoService.vaciar(usuario.idUsuario());
        io.exito("Carrito vaciado.");
        io.enter();
    }

    // --------------------------------------------------------------- COMPRA

    /**
     * Confirma la compra.
     *
     * <p>Primero muestra el carrito y <b>pregunta si se quiere comprar</b>. La
     * direccion se pide recien despues de que el cliente dijo que si: pedirla
     * antes obligaba a inventar una para poder salir de la pantalla.</p>
     *
     * @return {@code true} si la compra se concreto
     */
    private boolean confirmarCompra(UsuarioDTO usuario) {
        CarritoDTO carrito = carritoService.ver(usuario.idUsuario());

        io.titulo("Confirmar compra");
        imprimirCarrito(carrito);

        if (carrito.detalles().isEmpty()) {
            io.enter();
            return false;
        }

        io.separador();
        if (!io.confirmar("Confirmar la compra por " + io.plata(carrito.sumaTotal()) + "?")) {
            io.aviso("Compra cancelada. El carrito queda como estaba.");
            io.enter();
            return false;
        }

        String direccion = io.leerValidado(
                ConfirmarPedidoRequest.class, "direccion", "Direccion de envio");
        if (direccion == null) {
            io.aviso("Compra cancelada. El carrito queda como estaba.");
            io.enter();
            return false;
        }

        PedidoDTO pedido = pedidoService.confirmar(
                usuario.idUsuario(), new ConfirmarPedidoRequest(direccion));

        io.titulo("Compra confirmada");
        imprimirPedido(pedido);
        io.exito("El pedido quedo en estado '" + pedido.estado() + "'.");
        io.enter();
        return true;
    }

    /**
     * Confirma la compra devolviendo si se concreto, atrapando los errores de
     * negocio para no sacar al cliente de la pantalla del carrito.
     */
    private boolean confirmarConManejoDeError(UsuarioDTO usuario) {
        try {
            return confirmarCompra(usuario);
        } catch (StockInsuficienteException e) {
            io.error(e.getMessage());
            io.aviso("Faltan " + e.getFaltante() + " unidades de '"
                    + e.getNombreProducto() + "'. Ajusta la cantidad y volve a intentar.");
            io.enter();
            return false;
        } catch (RecursoNoEncontradoException | ReglaNegocioException e) {
            io.error(e.getMessage());
            io.enter();
            return false;
        }
    }

    private void verHistorial(UsuarioDTO usuario) {
        io.titulo("Mis compras");
        List<PedidoDTO> pedidos = pedidoService.historial(usuario.idUsuario());
        if (pedidos.isEmpty()) {
            io.aviso("Todavia no hiciste ninguna compra.");
            io.enter();
            return;
        }
        pedidos.forEach(this::imprimirPedido);
        io.printf("%n  %d compra(s)", pedidos.size());
        io.enter();
    }

    private void imprimirPedido(PedidoDTO pedido) {
        io.separador();
        io.printf("  Pedido #%d   %s   %s", pedido.idPedido(),
                pedido.fecha().toLocalDate(), pedido.estado().toUpperCase());
        io.printf("  Envio a: %s   |   Pago: %s", pedido.direccion(), pedido.medioPago());
        for (DetallePedidoDTO d : pedido.detalles()) {
            io.printf("    %3d x %-36s %14s = %14s",
                    d.cantidad(), recortar(d.nombreProducto(), 36),
                    io.plata(d.precioUnitario()), io.plata(d.subTotal()));
        }
        io.printf("  %-49s %15s", "TOTAL", io.plata(pedido.total()));
    }

    private String recortar(String texto, int largo) {
        if (texto == null) return "";
        return texto.length() <= largo ? texto : texto.substring(0, largo - 1) + "…";
    }
}
