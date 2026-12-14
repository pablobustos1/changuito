package com.tpo.almacen.console;

import com.tpo.almacen.dto.MovimientoStockDTO;
import com.tpo.almacen.dto.ProductoDTO;
import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.CategoriaRequest;
import com.tpo.almacen.dto.request.ProductoRequest;
import com.tpo.almacen.dto.request.ProveedorRequest;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.model.Categoria;
import com.tpo.almacen.model.Proveedor;
import com.tpo.almacen.service.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Menu del administrador: catalogo, proveedores, stock y auditoria. */
@Component
@Profile("consola")
public class MenuAdministrador {

    private final ConsolaIO io;
    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final ProveedorService proveedorService;
    private final MovimientoStockService movimientoStockService;

    public MenuAdministrador(ConsolaIO io, ProductoService productoService,
                             CategoriaService categoriaService,
                             ProveedorService proveedorService,
                             MovimientoStockService movimientoStockService) {
        this.io = io;
        this.productoService = productoService;
        this.categoriaService = categoriaService;
        this.proveedorService = proveedorService;
        this.movimientoStockService = movimientoStockService;
    }

    public void mostrar(UsuarioDTO usuario) {
        boolean seguir = true;
        while (seguir) {
            io.titulo("Administrador - " + usuario.nombre() + " " + usuario.apellido());
            io.print("  --- Productos ---");
            io.print("  1. Ver todos los productos");
            io.print("  2. Agregar producto");
            io.print("  3. Modificar producto");
            io.print("  4. Dar de baja un producto");
            io.print("  5. Volver a publicar un producto");
            io.print("  --- Stock ---");
            io.print("  6. ALERTAS - productos con poco stock");
            io.print("  7. Ver stock de todos los productos");
            io.print("  8. Ver movimientos de stock");
            io.print("  --- Proveedores ---");
            io.print("  9. Ver proveedores");
            io.print(" 10. Agregar proveedor");
            io.print(" 11. Dar de baja un proveedor");
            io.print(" 12. Reactivar un proveedor");
            io.print("  --- Categorias ---");
            io.print(" 13. Ver categorias");
            io.print(" 14. Agregar categoria");
            io.print("  0. Cerrar sesion");
            io.separador();

            try {
                switch (io.leerEntero("Opcion", 0, 14)) {
                    case 1 -> verProductos();
                    case 2 -> agregarProducto();
                    case 3 -> modificarProducto();
                    case 4 -> darDeBajaProducto();
                    case 5 -> publicarProducto();
                    case 6 -> verAlertas();
                    case 7 -> verStock();
                    case 8 -> verMovimientos();
                    case 9 -> verProveedores();
                    case 10 -> agregarProveedor();
                    case 11 -> darDeBajaProveedor();
                    case 12 -> reactivarProveedor();
                    case 13 -> verCategorias();
                    case 14 -> agregarCategoria();
                    case 0 -> seguir = false;
                    default -> { }
                }
            } catch (RecursoNoEncontradoException | ReglaNegocioException e) {
                io.error(e.getMessage());
                io.enter();
            }
        }
    }

    // ------------------------------------------------------------ PRODUCTOS

    private void verProductos() {
        io.titulo("Todos los productos");
        imprimirProductos(productoService.listarTodos());
        io.enter();
    }

    private void imprimirProductos(List<ProductoDTO> productos) {
        if (productos.isEmpty()) {
            io.aviso("No hay productos cargados.");
            return;
        }
        io.printf("  %-5s %-32s %14s %7s %-12s %s",
                "ID", "PRODUCTO", "PRECIO", "STOCK", "ESTADO", "CATEGORIA");
        io.separador();
        for (ProductoDTO p : productos) {
            io.printf("  %-5d %-32s %14s %7d %-12s %s",
                    p.idProducto(), recortar(p.nombre(), 32), io.plata(p.precio()),
                    p.stockActual(),
                    Boolean.TRUE.equals(p.disponible()) ? "publicado" : "DADO DE BAJA",
                    p.nombreCategoria());
        }
        io.printf("%n  %d producto(s)", productos.size());
    }

    private void agregarProducto() {
        io.titulo("Nuevo producto");
        List<Categoria> categorias = categoriaService.listar();
        if (categorias.isEmpty()) {
            io.aviso("Primero hay que crear al menos una categoria (opcion 13).");
            io.enter();
            return;
        }
        categorias.forEach(c -> io.printf("  [%d] %s", c.getIdCategoria(), c.getNombre()));
        io.separador();

        Class<ProductoRequest> f = ProductoRequest.class;

        String nombre = io.leerValidado(f, "nombre", "Nombre");
        if (nombre == null) { cancelado(); return; }

        String detalle = io.leerValidado(f, "detalle", "Detalle");
        if (detalle == null) { cancelado(); return; }

        BigDecimal precio = io.leerDecimalValidado(f, "precio", "Precio");
        int stock = io.leerEnteroValidado(f, "stockActual", "Stock inicial");
        int idCategoria = io.leerEntero("Id de categoria");

        ProductoDTO creado = productoService.crear(
                new ProductoRequest(nombre, detalle, precio, stock, idCategoria, null));

        io.exito("Producto creado con id " + creado.idProducto() + ".");
        if (!Boolean.TRUE.equals(creado.disponible())) {
            io.aviso("Nacio sin stock, asi que no aparece en el catalogo hasta reponerlo.");
        }
        io.enter();
    }

    private void modificarProducto() {
        io.titulo("Modificar producto");
        imprimirProductos(productoService.listarTodos());
        io.separador();

        int id = io.leerEntero("Id del producto");
        ProductoDTO actual = productoService.obtener(id);
        io.printf("  Actual: %s | %s | %s", actual.nombre(), actual.detalle(),
                io.plata(actual.precio()));
        io.aviso("El stock no se edita desde aca: solo cambia por ventas y reposiciones.");
        io.separador();

        Class<ProductoRequest> f = ProductoRequest.class;
        String nombre = io.leerValidado(f, "nombre", "Nuevo nombre");
        if (nombre == null) { cancelado(); return; }

        String detalle = io.leerValidado(f, "detalle", "Nuevo detalle");
        if (detalle == null) { cancelado(); return; }

        BigDecimal precio = io.leerDecimalValidado(f, "precio", "Nuevo precio");
        int idCategoria = io.leerEntero("Id de categoria");

        // El stock que se manda da igual: ProductoService lo descarta. La
        // imagen se repite tal cual porque esta pantalla no la edita, y si se
        // mandara null borraria la que ya tenia.
        productoService.actualizar(id, new ProductoRequest(
                nombre, detalle, precio, actual.stockActual(), idCategoria, actual.imagen()));

        io.exito("Producto actualizado.");
        io.enter();
    }

    private void darDeBajaProducto() {
        io.titulo("Dar de baja un producto");
        imprimirProductos(productoService.listarTodos());
        io.separador();

        int id = io.leerEntero("Id del producto");
        ProductoDTO producto = productoService.obtener(id);

        if (!io.confirmar("Dar de baja '" + producto.nombre() + "'?")) {
            io.aviso("Operacion cancelada.");
            io.enter();
            return;
        }
        productoService.darDeBaja(id);
        io.exito("Producto dado de baja. La fila se conserva: los comprobantes "
                + "anteriores lo siguen referenciando.");
        io.enter();
    }

    private void publicarProducto() {
        io.titulo("Volver a publicar");
        imprimirProductos(productoService.listarTodos());
        io.separador();

        int id = io.leerEntero("Id del producto");
        productoService.activar(id);
        io.exito("Producto publicado de nuevo.");
        io.enter();
    }

    // ---------------------------------------------------------------- STOCK

    /**
     * Panel de alertas: productos con menos de cinco unidades.
     *
     * <p>Separa los agotados de los que estan por agotarse porque piden acciones
     * distintas: uno ya se dejo de vender, el otro todavia esta a tiempo. El
     * umbral vive en {@link ProductoService#UMBRAL_ALERTA}, no escrito a mano
     * aca.</p>
     */
    private void verAlertas() {
        io.titulo("Alertas de stock");
        List<ProductoDTO> alertas = productoService.listarAlertasDeStock();

        if (alertas.isEmpty()) {
            io.exito("Ningun producto por debajo de " + ProductoService.UMBRAL_ALERTA
                    + " unidades. No hay nada que reponer.");
            io.enter();
            return;
        }

        List<ProductoDTO> agotados = alertas.stream()
                .filter(p -> p.stockActual() == 0).toList();
        List<ProductoDTO> porAgotarse = alertas.stream()
                .filter(p -> p.stockActual() > 0).toList();

        if (!agotados.isEmpty()) {
            io.printf("%n  SIN STOCK - ya no se pueden vender (%d)", agotados.size());
            io.separador();
            imprimirLineaDeAlerta(agotados);
        }

        if (!porAgotarse.isEmpty()) {
            io.printf("%n  POR AGOTARSE - menos de %d unidades (%d)",
                    ProductoService.UMBRAL_ALERTA, porAgotarse.size());
            io.separador();
            imprimirLineaDeAlerta(porAgotarse);
        }

        io.separador();
        io.printf("  %d producto(s) requieren atencion", alertas.size());
        io.enter();
    }

    private void imprimirLineaDeAlerta(List<ProductoDTO> productos) {
        io.printf("  %-5s %-36s %7s %-14s %s", "ID", "PRODUCTO", "STOCK", "ESTADO", "CATEGORIA");
        for (ProductoDTO p : productos) {
            io.printf("  %-5d %-36s %7d %-14s %s",
                    p.idProducto(), recortar(p.nombre(), 36), p.stockActual(),
                    Boolean.TRUE.equals(p.disponible()) ? "publicado" : "dado de baja",
                    p.nombreCategoria());
        }
    }

    /**
     * Stock de todos los productos, ordenado.
     *
     * <p>Se listan todos y se elige el orden, en vez de pedir un numero de
     * corte: preguntar "hasta cuanto stock mostrar" obliga a saber de antemano
     * que se esta buscando, y esconde el resto del inventario.</p>
     */
    private void verStock() {
        io.titulo("Stock de todos los productos");
        io.print("  1. De menor a mayor stock (los criticos primero)");
        io.print("  2. De mayor a menor stock");
        io.separador();

        boolean ascendente = io.leerEntero("Orden", 1, 2) == 1;
        List<ProductoDTO> productos = productoService.listarOrdenadosPorStock(ascendente);

        if (productos.isEmpty()) {
            io.aviso("No hay productos cargados.");
            io.enter();
            return;
        }

        io.printf("%n  %-5s %-36s %7s %-14s %s",
                "ID", "PRODUCTO", "STOCK", "ESTADO", "CATEGORIA");
        io.separador();
        for (ProductoDTO p : productos) {
            String estado;
            if (p.stockActual() == 0) {
                estado = "AGOTADO";
            } else if (p.stockActual() < ProductoService.UMBRAL_ALERTA) {
                estado = "POCO STOCK";
            } else {
                estado = Boolean.TRUE.equals(p.disponible()) ? "ok" : "dado de baja";
            }
            io.printf("  %-5d %-36s %7d %-14s %s",
                    p.idProducto(), recortar(p.nombre(), 36), p.stockActual(),
                    estado, p.nombreCategoria());
        }

        long criticos = productos.stream()
                .filter(p -> p.stockActual() < ProductoService.UMBRAL_ALERTA).count();
        io.separador();
        io.printf("  %d producto(s) en total | %d por debajo de %d unidades",
                productos.size(), criticos, ProductoService.UMBRAL_ALERTA);
        io.enter();
    }

    private void verMovimientos() {
        io.titulo("Movimientos de stock");
        List<MovimientoStockDTO> movimientos = movimientoStockService.listar();

        if (movimientos.isEmpty()) {
            io.aviso("Todavia no hubo movimientos de stock.");
            io.enter();
            return;
        }
        io.printf("  %-5s %-19s %-9s %6s  %s", "ID", "FECHA", "TIPO", "CANT", "PRODUCTO / MOTIVO");
        io.separador();
        for (MovimientoStockDTO m : movimientos) {
            io.printf("  %-5d %-19s %-9s %6d  %s (%s)",
                    m.idMovimiento(), m.fecha().toString().replace('T', ' '),
                    m.tipo().toUpperCase(), m.cantidad(),
                    recortar(m.nombreProducto(), 28), m.detalle());
        }
        io.printf("%n  %d movimiento(s)", movimientos.size());
        io.enter();
    }

    // ----------------------------------------------------------- PROVEEDORES

    private void verProveedores() {
        io.titulo("Proveedores");
        boolean incluirInactivos = io.confirmar("Incluir los dados de baja?");
        List<Proveedor> proveedores = proveedorService.listar(incluirInactivos);

        if (proveedores.isEmpty()) {
            io.aviso("No hay proveedores cargados.");
            io.enter();
            return;
        }
        io.printf("  %-5s %-30s %-32s %-14s %s",
                "ID", "NOMBRE", "DIRECCION", "TELEFONO", "ESTADO");
        io.separador();
        for (Proveedor p : proveedores) {
            io.printf("  %-5d %-30s %-32s %-14s %s",
                    p.getIdProveedor(), recortar(p.getNombre(), 30),
                    recortar(p.getDireccion(), 32), p.getTelefono(),
                    Boolean.TRUE.equals(p.getActivo()) ? "activo" : "DADO DE BAJA");
        }
        io.printf("%n  %d proveedor(es)", proveedores.size());
        io.enter();
    }

    private void agregarProveedor() {
        io.titulo("Nuevo proveedor");
        io.print("  Escribi 0 en cualquier campo para cancelar.");
        io.separador();

        Class<ProveedorRequest> f = ProveedorRequest.class;

        String nombre = io.leerValidado(f, "nombre", "Nombre");
        if (nombre == null) { cancelado(); return; }

        String direccion = io.leerValidado(f, "direccion", "Direccion");
        if (direccion == null) { cancelado(); return; }

        String telefono = io.leerValidado(f, "telefono", "Telefono (10 digitos)");
        if (telefono == null) { cancelado(); return; }

        Proveedor creado = proveedorService.crear(
                new ProveedorRequest(nombre, direccion, telefono));
        io.exito("Proveedor creado con id " + creado.getIdProveedor() + ".");
        io.enter();
    }

    private void cancelado() {
        io.aviso("Operacion cancelada.");
        io.enter();
    }

    private void darDeBajaProveedor() {
        io.titulo("Dar de baja un proveedor");
        proveedorService.listar(false).forEach(p ->
                io.printf("  [%d] %s", p.getIdProveedor(), p.getNombre()));
        io.separador();

        int id = io.leerEntero("Id del proveedor");
        proveedorService.darDeBaja(id);
        io.exito("Proveedor dado de baja. Se conserva su historial.");
        io.enter();
    }

    private void reactivarProveedor() {
        io.titulo("Reactivar un proveedor");
        proveedorService.listar(true).stream()
                .filter(p -> !Boolean.TRUE.equals(p.getActivo()))
                .forEach(p -> io.printf("  [%d] %s", p.getIdProveedor(), p.getNombre()));
        io.separador();

        int id = io.leerEntero("Id del proveedor");
        proveedorService.activar(id);
        io.exito("Proveedor reactivado.");
        io.enter();
    }

    // ------------------------------------------------------------ CATEGORIAS

    private void verCategorias() {
        io.titulo("Categorias");
        List<Categoria> categorias = categoriaService.listar();
        if (categorias.isEmpty()) {
            io.aviso("No hay categorias cargadas.");
        } else {
            categorias.forEach(c -> io.printf("  [%d] %-15s %s",
                    c.getIdCategoria(), c.getNombre(), c.getDetalle()));
        }
        io.enter();
    }

    private void agregarCategoria() {
        io.titulo("Nueva categoria");
        Class<CategoriaRequest> f = CategoriaRequest.class;
        String nombre = io.leerValidado(f, "nombre", "Nombre");
        if (nombre == null) { cancelado(); return; }

        String detalle = io.leerValidado(f, "detalle", "Detalle");
        if (detalle == null) { cancelado(); return; }

        Categoria creada = categoriaService.crear(new CategoriaRequest(nombre, detalle));
        io.exito("Categoria creada con id " + creada.getIdCategoria() + ".");
        io.enter();
    }

    private String recortar(String texto, int largo) {
        if (texto == null) return "";
        return texto.length() <= largo ? texto : texto.substring(0, largo - 1) + "…";
    }
}
