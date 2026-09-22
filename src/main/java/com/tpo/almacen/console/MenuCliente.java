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
            io.print("  3. Agregar producto al carrito");
            io.print("  4. Ver mi carrito");
            io.print("  5. Cambiar cantidad de un producto");
            io.print("  6. Quitar un producto del carrito");
            io.print("  7. Vaciar el carrito");
            io.print("  8. Confirmar la compra");
            io.print("  9. Ver mis compras anteriores");
            io.print("  0. Cerrar sesion");
            io.separador();

            // Un unico try/catch por iteracion: las excepciones del dominio se
            // traducen a un mensaje, igual que el advice las traduce a un codigo
            // HTTP. El menu nunca se cae por una regla de negocio incumplida.
            try {
                switch (io.leerEntero("Opcion", 0, 9)) {
                    case 1 -> verCatalogo();
                    case 2 -> verPorCategoria();
                    case 3 -> agregarAlCarrito(usuario);
                    case 4 -> verCarrito(usuario);
                    case 5 -> cambiarCantidad(usuario);
                    case 6 -> quitarProducto(usuario);
                    case 7 -> vaciarCarrito(usuario);
                    case 8 -> confirmarCompra(usuario);
                    case 9 -> verHistorial(usuario);
                    case 0 -> seguir = false;
                    default -> { }
                }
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
    }

    // ------------------------------------------------------------- CATALOGO

    private void verCatalogo() {
        io.titulo("Catalogo");
        imprimirProductos(productoService.listarCatalogo());
        io.enter();
    }

    private void verPorCategoria() {
        io.titulo("Categorias");
        List<Categoria> categorias = categoriaService.listar();
        if (categorias.isEmpty()) {
            io.aviso("No hay categorias cargadas.");
            io.enter();
            return;
        }
        categorias.forEach(c -> io.printf("  [%d] %-15s %s",
                c.getIdCategoria(), c.getNombre(), c.getDetalle()));
        io.separador();

        int id = io.leerEntero("Id de categoria");
        io.titulo("Catalogo");
        imprimirProductos(productoService.listarCatalogoPorCategoria(id));
        io.enter();
    }

    private void imprimirProductos(List<ProductoDTO> productos) {
        if (productos.isEmpty()) {
            io.aviso("No hay productos para mostrar.");
            return;
        }
        io.printf("  %-5s %-32s %14s %7s  %s", "ID", "PRODUCTO", "PRECIO", "STOCK", "CATEGORIA");
        io.separador();
        for (ProductoDTO p : productos) {
            io.printf("  %-5d %-32s %14s %7d  %s",
                    p.idProducto(), recortar(p.nombre(), 32), io.plata(p.precio()),
                    p.stockActual(), p.nombreCategoria());
        }
        io.printf("%n  %d producto(s)", productos.size());
    }

    // -------------------------------------------------------------- CARRITO

    private void agregarAlCarrito(UsuarioDTO usuario) {
        io.titulo("Agregar al carrito");
        imprimirProductos(productoService.listarCatalogo());
        io.separador();

        int idProducto = io.leerEntero("Id de producto");
        int cantidad = io.leerEntero("Cantidad");

        CarritoDTO carrito = carritoService.agregarProducto(
                usuario.idUsuario(), new AgregarAlCarritoRequest(idProducto, cantidad));

        io.exito("Producto agregado.");
        imprimirCarrito(carrito);
        io.enter();
    }

    private void verCarrito(UsuarioDTO usuario) {
        io.titulo("Mi carrito");
        imprimirCarrito(carritoService.ver(usuario.idUsuario()));
        io.enter();
    }

    private void imprimirCarrito(CarritoDTO carrito) {
        if (carrito.detalles().isEmpty()) {
            io.aviso("El carrito esta vacio.");
            return;
        }
        io.printf("  %-5s %-32s %7s %14s %14s", "ID", "PRODUCTO", "CANT", "PRECIO", "SUBTOTAL");
        io.separador();
        for (DetalleCarritoDTO d : carrito.detalles()) {
            io.printf("  %-5d %-32s %7d %14s %14s",
                    d.idProducto(), recortar(d.nombreProducto(), 32), d.cantidad(),
                    io.plata(d.precioActual()), io.plata(d.subTotal()));
        }
        io.separador();
        io.printf("  %-45s %6d items", "", carrito.cantidadItems());
        io.printf("  %-45s %15s", "TOTAL", io.plata(carrito.sumaTotal()));
    }

    private void cambiarCantidad(UsuarioDTO usuario) {
        io.titulo("Cambiar cantidad");
        CarritoDTO carrito = carritoService.ver(usuario.idUsuario());
        imprimirCarrito(carrito);
        if (carrito.detalles().isEmpty()) {
            io.enter();
            return;
        }
        io.separador();
        int idProducto = io.leerEntero("Id de producto");
        int cantidad = io.leerEntero("Nueva cantidad");

        imprimirCarrito(carritoService.actualizarCantidad(
                usuario.idUsuario(), idProducto, new ActualizarCantidadRequest(cantidad)));
        io.exito("Cantidad actualizada.");
        io.enter();
    }

    private void quitarProducto(UsuarioDTO usuario) {
        io.titulo("Quitar del carrito");
        CarritoDTO carrito = carritoService.ver(usuario.idUsuario());
        imprimirCarrito(carrito);
        if (carrito.detalles().isEmpty()) {
            io.enter();
            return;
        }
        io.separador();
        int idProducto = io.leerEntero("Id de producto a quitar");

        imprimirCarrito(carritoService.quitarProducto(usuario.idUsuario(), idProducto));
        io.exito("Producto quitado.");
        io.enter();
    }

    private void vaciarCarrito(UsuarioDTO usuario) {
        io.titulo("Vaciar carrito");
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

    private void confirmarCompra(UsuarioDTO usuario) {
        io.titulo("Confirmar compra");
        CarritoDTO carrito = carritoService.ver(usuario.idUsuario());
        imprimirCarrito(carrito);

        if (carrito.detalles().isEmpty()) {
            io.enter();
            return;
        }

        io.separador();
        String direccion = io.leerTextoObligatorio("Direccion de envio");

        if (!io.confirmar("Confirmar la compra por " + io.plata(carrito.sumaTotal()) + "?")) {
            io.aviso("Compra cancelada. El carrito queda como estaba.");
            io.enter();
            return;
        }

        PedidoDTO pedido = pedidoService.confirmar(
                usuario.idUsuario(), new ConfirmarPedidoRequest(direccion));

        io.titulo("Compra confirmada");
        imprimirPedido(pedido);
        io.exito("El pedido quedo en estado '" + pedido.estado() + "'.");
        io.enter();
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
            io.printf("    %3d x %-32s %14s = %14s",
                    d.cantidad(), recortar(d.nombreProducto(), 32),
                    io.plata(d.precioUnitario()), io.plata(d.subTotal()));
        }
        io.printf("  %-45s %15s", "TOTAL", io.plata(pedido.total()));
    }

    private String recortar(String texto, int largo) {
        if (texto == null) return "";
        return texto.length() <= largo ? texto : texto.substring(0, largo - 1) + "…";
    }
}
