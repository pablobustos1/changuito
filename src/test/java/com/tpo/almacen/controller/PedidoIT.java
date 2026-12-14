package com.tpo.almacen.controller;

import com.tpo.almacen.model.*;
import com.tpo.almacen.repository.*;
import com.tpo.almacen.security.JwtService;
import com.tpo.almacen.service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Test de integracion de la confirmacion de pedidos. Requiere MySQL andando. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PedidoIT {

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RolRepository rolRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private CarritoRepository carritoRepository;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private MovimientoStockRepository movimientoStockRepository;
    @Autowired private JwtService jwtService;

    private Usuario usuario;
    private Categoria categoria;

    private static final String DIRECCION = """
            {"direccion": "Av. Siempreviva 742"}""";

    @BeforeEach
    void preparar() {
        Rol cliente = rolRepository.findByTipo("Cliente").orElseThrow();
        usuario = usuarioRepository.save(new Usuario(
                "Ana", "Perez", "pedido.it@mail.com", "1155550000", "$2a$10$hash", cliente));
        categoria = categoriaRepository.save(new Categoria("Pedido IT", "Categoria de prueba"));
    }

    private int id() { return usuario.getIdUsuario(); }

    private Producto producto(String nombre, String precio, int stock) {
        return productoRepository.save(new Producto(
                nombre, "detalle", new BigDecimal(precio), stock, categoria));
    }

    /** Agrega el token de Ana: carrito y pedidos por usuario exigen ser el dueno o Administrador. */
    private MockHttpServletRequestBuilder autenticado(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + jwtService.generar(id(), "Cliente"));
    }

    /** Token de un Administrador que no existe como fila: alcanza para el rol, no hace falta persistirlo. */
    private MockHttpServletRequestBuilder comoAdministrador(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + jwtService.generar(-1, "Administrador"));
    }

    private void alCarrito(Producto p, int cantidad) throws Exception {
        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idProducto": %d, "cantidad": %d}"""
                                .formatted(p.getIdProducto(), cantidad))))
                .andExpect(status().isOk());
    }

    // -------------------------------------------------------------- EL CAMINO

    @Test
    @DisplayName("Confirmar genera el comprobante con 201, estado pagado y total correcto")
    void confirmarGeneraElPedido() throws Exception {
        Producto yerba = producto("Yerba IT", "3500.00", 10);
        Producto azucar = producto("Azucar IT", "1200.50", 10);
        alCarrito(yerba, 2);
        alCarrito(azucar, 3);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.estado").value("pagado"))
                .andExpect(jsonPath("$.medioPago").value("Transferencia"))
                .andExpect(jsonPath("$.direccion").value("Av. Siempreviva 742"))
                .andExpect(jsonPath("$.nombreUsuario").value("Ana Perez"))
                .andExpect(jsonPath("$.detalles.length()").value(2))
                // 2 x 3500.00 + 3 x 1200.50
                .andExpect(jsonPath("$.total").value(10601.50))
                .andExpect(jsonPath("$.fecha").exists());
    }

    @Test
    @DisplayName("Confirmar descuenta el stock de cada producto")
    void confirmarDescuentaStock() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 4);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)));

        Producto recargado = productoRepository.findById(yerba.getIdProducto()).orElseThrow();
        assertEquals(6, recargado.getStockActual());
        assertTrue(recargado.getDisponible());
    }

    @Test
    @DisplayName("Comprar el ultimo producto lo despublica del catalogo")
    void alAgotarseSeDespublica() throws Exception {
        Producto ultimo = producto("Ultimo IT", "1000.00", 2);
        alCarrito(ultimo, 2);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)));

        Producto recargado = productoRepository.findById(ultimo.getIdProducto()).orElseThrow();
        assertEquals(0, recargado.getStockActual());
        assertFalse(recargado.getDisponible(),
                "Un producto agotado no debe poder seguir comprandose");

        String catalogo = mockMvc.perform(get("/api/productos"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(catalogo.contains("Ultimo IT"));
    }

    @Test
    @DisplayName("Confirmar registra un movimiento de salida por linea")
    void confirmarRegistraMovimientos() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        Producto azucar = producto("Azucar IT", "500.00", 10);
        alCarrito(yerba, 2);
        alCarrito(azucar, 3);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)));

        var movimientos = movimientoStockRepository
                .findByProducto_IdProductoOrderByFechaDesc(yerba.getIdProducto());
        assertEquals(1, movimientos.size());
        assertEquals("salida", movimientos.get(0).getTipo());
        assertEquals(2, movimientos.get(0).getCantidad());
        assertTrue(movimientos.get(0).getDetalle().startsWith("Venta - pedido #"));

        // Auditoria de stock: es informacion interna del almacen, solo Administrador.
        mockMvc.perform(comoAdministrador(get("/api/movimientos").param("tipo", "salida")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("salida"));
    }

    @Test
    @DisplayName("Confirmar vacia el carrito pero conserva la entidad")
    void confirmarVaciaElCarrito() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 2);
        Integer idCarrito = carritoRepository.findByUsuario_IdUsuario(id())
                .orElseThrow().getIdCarrito();

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)));

        mockMvc.perform(autenticado(get("/api/carrito/" + id())))
                .andExpect(jsonPath("$.detalles").isEmpty())
                .andExpect(jsonPath("$.sumaTotal").value(0.00));

        assertTrue(carritoRepository.findById(idCarrito).isPresent(),
                "El carrito se vacia para reutilizarlo, no se borra");
    }

    // -------------------------------------------------------- PRECIO CONGELADO

    @Test
    @DisplayName("Cambiar el precio despues no altera un comprobante ya emitido")
    void elPrecioQuedaCongelado() throws Exception {
        Producto yerba = producto("Yerba IT", "3500.00", 10);
        alCarrito(yerba, 2);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(jsonPath("$.detalles[0].precioUnitario").value(3500.00))
                .andExpect(jsonPath("$.total").value(7000.00));

        // El almacen duplica el precio despues de la venta.
        yerba.setPrecio(new BigDecimal("7000.00"));
        productoRepository.save(yerba);

        mockMvc.perform(autenticado(get("/api/pedidos/usuario/" + id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].detalles[0].precioUnitario").value(3500.00))
                .andExpect(jsonPath("$[0].total").value(7000.00));
    }

    // ------------------------------------------------------------ LOS RECHAZOS

    @Test
    @DisplayName("Confirmar un carrito vacio devuelve 409")
    void carritoVacio() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 1);
        mockMvc.perform(autenticado(delete("/api/carrito/" + id())));

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("El carrito esta vacio, no hay nada que confirmar"));
    }

    @Test
    @DisplayName("Confirmar rechaza el carrito de una cuenta Administrador")
    void administradorNoPuedeConfirmar() throws Exception {
        // El carrito se arma por fuera de la API (CarritoService.agregarProducto
        // ya rechaza esto antes): esto prueba que PedidoService.confirmar
        // tambien corta, por si alguna vez el carrito llega con lineas.
        Rol administrador = rolRepository.findByTipo("Administrador").orElseThrow();
        Usuario admin = usuarioRepository.save(new Usuario(
                "Admin", "IT", "admin.pedido.it@mail.com", "1155550002", "$2a$10$hash", administrador));
        Producto yerba = producto("Yerba IT", "1000.00", 10);

        Carrito carrito = new Carrito(admin);
        carrito.agregarDetalle(new DetalleCarrito(yerba, 1, new BigDecimal("1000.00")));
        carrito.setSumaTotal(new BigDecimal("1000.00"));
        carritoRepository.save(carrito);

        long pedidosAntes = pedidoRepository.count();

        mockMvc.perform(post("/api/pedidos/usuario/" + admin.getIdUsuario())
                        .header("Authorization", "Bearer " + jwtService.generar(admin.getIdUsuario(), "Administrador"))
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("no pueden comprar")));

        assertEquals(pedidosAntes, pedidoRepository.count(), "No debe haberse generado ningun pedido");
    }

    @Test
    @DisplayName("Confirmar rechaza a un Administrador que confirma el carrito de otro Cliente")
    void administradorNoPuedeConfirmarElCarritoDeOtroCliente() throws Exception {
        // La compra es un acto estrictamente personal del dueno del carrito:
        // ni siquiera un Administrador puede confirmarla en su nombre.
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 1);

        long pedidosAntes = pedidoRepository.count();

        mockMvc.perform(comoAdministrador(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(status().isForbidden());

        assertEquals(pedidosAntes, pedidoRepository.count(), "No debe haberse generado ningun pedido");
    }

    @Test
    @DisplayName("Confirmar sin carrito devuelve 404")
    void sinCarrito() throws Exception {
        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Confirmar sin direccion devuelve 400")
    void sinDireccion() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 1);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direccion": ""}""")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.direccion")
                        .value("La direccion de envio es obligatoria"));
    }

    @Test
    @DisplayName("Si el stock bajo despues de armar el carrito, confirmar devuelve 409")
    void stockQueSeFueEntreMedio() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 8);

        // Otro cliente se llevo unidades mientras este armaba el carrito.
        yerba.setStockActual(3);
        productoRepository.save(yerba);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.producto").value("Yerba IT"))
                .andExpect(jsonPath("$.errores.solicitado").value("8"))
                .andExpect(jsonPath("$.errores.disponible").value("3"))
                .andExpect(jsonPath("$.errores.faltante").value("5"));
    }

    @Test
    @DisplayName("Un rechazo no deja pedido, ni descuenta stock, ni vacia el carrito")
    void elRechazoNoDejaRastro() throws Exception {
        Producto ok = producto("Alcanza IT", "1000.00", 100);
        Producto falla = producto("NoAlcanza IT", "1000.00", 10);
        alCarrito(ok, 5);
        alCarrito(falla, 5);

        // El segundo producto se queda sin stock suficiente.
        falla.setStockActual(1);
        productoRepository.save(falla);

        long pedidosAntes = pedidoRepository.count();
        long movimientosAntes = movimientoStockRepository.count();

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(status().isConflict());

        assertEquals(pedidosAntes, pedidoRepository.count(),
                "No debe haber quedado un pedido a medio crear");
        assertEquals(movimientosAntes, movimientoStockRepository.count(),
                "No debe haber quedado ningun movimiento de stock");

        // El producto que si alcanzaba tampoco se toco.
        assertEquals(100, productoRepository.findById(ok.getIdProducto())
                .orElseThrow().getStockActual(),
                "La validacion previa evita descontar productos de lineas anteriores");

        mockMvc.perform(autenticado(get("/api/carrito/" + id())))
                .andExpect(jsonPath("$.detalles.length()").value(2));
    }

    @Test
    @DisplayName("Confirmar con un producto dado de baja devuelve 409 nombrandolo")
    void productoDadoDeBajaEnElCarrito() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 2);

        yerba.setDisponible(false);
        productoRepository.save(yerba);

        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("Yerba IT")));
    }

    // ------------------------------------------------------------- HISTORIAL

    @Test
    @DisplayName("El historial devuelve los pedidos del usuario con sus lineas")
    void historial() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 100);
        alCarrito(yerba, 2);
        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)));

        alCarrito(yerba, 1);
        mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)));

        mockMvc.perform(autenticado(get("/api/pedidos/usuario/" + id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].detalles.length()").value(1));
    }

    @Test
    @DisplayName("GET /pedidos/{id} inexistente devuelve 404")
    void pedidoInexistente() throws Exception {
        // PedidoService.obtener busca el pedido antes de chequear propiedad: un id
        // que no existe da 404 igual, sin necesitar ningun token.
        mockMvc.perform(get("/api/pedidos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe Pedido con id 999999"));
    }

    @Test
    @DisplayName("No existe forma de borrar ni editar un pedido confirmado")
    void elComprobanteNoSeEditaNiSeBorra() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 1);
        String respuesta = mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andReturn().getResponse().getContentAsString();
        int idPedido = Integer.parseInt(respuesta.split("\"idPedido\":")[1].split(",")[0]);

        // 405 Method Not Allowed: la ruta existe pero el verbo no esta soportado,
        // lo resuelve el dispatcher antes de llegar a ningun chequeo de sesion.
        mockMvc.perform(delete("/api/pedidos/" + idPedido))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(put("/api/pedidos/" + idPedido)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());

        assertTrue(pedidoRepository.findById(idPedido).isPresent());
    }

    @Test
    @DisplayName("GET /pedidos (historial admin) ordena del mas reciente al mas antiguo")
    void historialAdminOrdenaPorFecha() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        alCarrito(yerba, 1);
        String respuestaViejo = mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andReturn().getResponse().getContentAsString();
        int idViejo = Integer.parseInt(respuestaViejo.split("\"idPedido\":")[1].split(",")[0]);

        alCarrito(yerba, 1);
        String respuestaNuevo = mockMvc.perform(autenticado(post("/api/pedidos/usuario/" + id())
                        .contentType(MediaType.APPLICATION_JSON).content(DIRECCION)))
                .andReturn().getResponse().getContentAsString();
        int idNuevo = Integer.parseInt(respuestaNuevo.split("\"idPedido\":")[1].split(",")[0]);

        // Los dos se confirman en el mismo instante de prueba: se fuerza una
        // diferencia de fecha clara para no depender de la precision de reloj.
        Pedido viejo = pedidoRepository.findById(idViejo).orElseThrow();
        viejo.setFecha(LocalDateTime.now().minusHours(2));
        pedidoRepository.save(viejo);
        Pedido nuevo = pedidoRepository.findById(idNuevo).orElseThrow();
        nuevo.setFecha(LocalDateTime.now().minusHours(1));
        pedidoRepository.save(nuevo);

        String historial = mockMvc.perform(comoAdministrador(get("/api/pedidos")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(historial.indexOf("\"idPedido\":" + idNuevo)
                < historial.indexOf("\"idPedido\":" + idViejo),
                "El pedido mas nuevo tiene que listarse antes que el mas viejo");
    }
}
