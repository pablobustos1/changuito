package com.tpo.almacen.controller;

import com.tpo.almacen.model.*;
import com.tpo.almacen.repository.*;
import com.tpo.almacen.security.JwtService;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Test de integracion del carrito. Requiere MySQL andando. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CarritoIT {

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RolRepository rolRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private CarritoRepository carritoRepository;
    @Autowired private JwtService jwtService;

    private Usuario usuario;
    private Categoria categoria;

    @BeforeEach
    void preparar() {
        Rol cliente = rolRepository.findByTipo("Cliente").orElseThrow();
        usuario = usuarioRepository.save(new Usuario(
                "Ana", "Perez", "carrito.it@mail.com", "1155550000", "$2a$10$hash", cliente));
        categoria = categoriaRepository.save(new Categoria("Carrito IT", "Categoria de prueba"));
    }

    private Producto producto(String nombre, String precio, int stock) {
        return productoRepository.save(new Producto(
                nombre, "detalle", new BigDecimal(precio), stock, categoria));
    }

    private String agregar(int idProducto, int cantidad) {
        return """
                {"idProducto": %d, "cantidad": %d}""".formatted(idProducto, cantidad);
    }

    private int id() { return usuario.getIdUsuario(); }

    /** Agrega el token de Ana: las rutas de carrito exigen ser el dueno o Administrador. */
    private MockHttpServletRequestBuilder autenticado(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + jwtService.generar(id(), "Cliente"));
    }

    /** Token de un Administrador que no existe como fila: alcanza para el rol, no hace falta persistirlo. */
    private MockHttpServletRequestBuilder comoAdministrador(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + jwtService.generar(-1, "Administrador"));
    }

    // ------------------------------------------------------------------ VER

    @Test
    @DisplayName("Ver el carrito de un usuario que nunca compro no crea ninguna fila")
    void verNoCreaCarrito() throws Exception {
        mockMvc.perform(autenticado(get("/api/carrito/" + id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCarrito").doesNotExist())
                .andExpect(jsonPath("$.detalles").isEmpty())
                .andExpect(jsonPath("$.cantidadItems").value(0));

        assertTrue(carritoRepository.findByUsuario_IdUsuario(id()).isEmpty(),
                "Una consulta no debe crear filas");
    }

    @Test
    @DisplayName("Ver el carrito de un usuario inexistente devuelve 404")
    void usuarioInexistente() throws Exception {
        // Con el token de Ana el id 999999 no es el propio ni hay sesion admin:
        // daria 403 antes de llegar al servicio. Un Administrador si llega al 404 real.
        mockMvc.perform(comoAdministrador(get("/api/carrito/999999")))
                .andExpect(status().isNotFound());
    }

    // -------------------------------------------------------------- AGREGAR

    @Test
    @DisplayName("Agregar un producto crea el carrito y calcula el total")
    void agregarCreaElCarritoYCalculaTotal() throws Exception {
        Producto yerba = producto("Yerba IT", "3500.00", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(yerba.getIdProducto(), 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCarrito").exists())
                .andExpect(jsonPath("$.detalles.length()").value(1))
                .andExpect(jsonPath("$.detalles[0].nombreProducto").value("Yerba IT"))
                .andExpect(jsonPath("$.detalles[0].precioActual").value(3500.00))
                .andExpect(jsonPath("$.detalles[0].subTotal").value(7000.00))
                .andExpect(jsonPath("$.cantidadItems").value(2))
                .andExpect(jsonPath("$.sumaTotal").value(7000.00));
    }

    @Test
    @DisplayName("El total suma los subtotales de varias lineas")
    void totalDeVariasLineas() throws Exception {
        Producto yerba = producto("Yerba IT", "3500.00", 10);
        Producto azucar = producto("Azucar IT", "1200.50", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 2))));

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(azucar.getIdProducto(), 3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles.length()").value(2))
                .andExpect(jsonPath("$.cantidadItems").value(5))
                // 2 x 3500.00 + 3 x 1200.50 = 7000.00 + 3601.50
                .andExpect(jsonPath("$.sumaTotal").value(10601.50));
    }

    @Test
    @DisplayName("Agregar dos veces el mismo producto suma cantidad, no duplica la linea")
    void agregarDosVecesSumaCantidad() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 2))));

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(yerba.getIdProducto(), 3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles.length()").value(1))
                .andExpect(jsonPath("$.detalles[0].cantidad").value(5))
                .andExpect(jsonPath("$.sumaTotal").value(5000.00));
    }

    @Test
    @DisplayName("El stock se controla sobre la cantidad acumulada, no sobre cada agregado")
    void elStockSeControlaSobreElAcumulado() throws Exception {
        Producto escaso = producto("Escaso IT", "100.00", 5);

        // 3 entran.
        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(escaso.getIdProducto(), 3))))
                .andExpect(status().isOk());

        // 3 mas tambien entrarian por separado, pero 6 en total no.
        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(escaso.getIdProducto(), 3))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.solicitado").value("6"))
                .andExpect(jsonPath("$.errores.disponible").value("5"));
    }

    @Test
    @DisplayName("Agregar no descuenta stock: el carrito no reserva")
    void agregarNoDescuentaStock() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 4))));

        Producto recargado = productoRepository.findById(yerba.getIdProducto()).orElseThrow();
        assertEquals(10, recargado.getStockActual(),
                "El stock debe seguir intacto hasta confirmar la compra");
    }

    @Test
    @DisplayName("Agregar un producto dado de baja devuelve 409")
    void noSeAgregaUnProductoDadoDeBaja() throws Exception {
        Producto oculto = producto("Oculto IT", "100.00", 10);
        oculto.setDisponible(false);
        productoRepository.save(oculto);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(oculto.getIdProducto(), 1))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("no esta disponible")));
    }

    @Test
    @DisplayName("Un Administrador no puede agregar productos a su propio carrito")
    void administradorNoPuedeComprar() throws Exception {
        Rol administrador = rolRepository.findByTipo("Administrador").orElseThrow();
        Usuario admin = usuarioRepository.save(new Usuario(
                "Admin", "IT", "admin.carrito.it@mail.com", "1155550001", "$2a$10$hash", administrador));
        Producto yerba = producto("Yerba IT", "1000.00", 10);

        mockMvc.perform(post("/api/carrito/" + admin.getIdUsuario() + "/items")
                        .header("Authorization", "Bearer " + jwtService.generar(admin.getIdUsuario(), "Administrador"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(yerba.getIdProducto(), 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("no pueden comprar")));

        assertTrue(carritoRepository.findByUsuario_IdUsuario(admin.getIdUsuario()).isEmpty(),
                "No debe quedar ningun carrito creado para la cuenta Administrador");
    }

    @Test
    @DisplayName("Agregar cantidad cero devuelve 400")
    void cantidadCeroEsInvalida() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(agregar(yerba.getIdProducto(), 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.cantidad").value("La cantidad debe ser al menos 1"));
    }

    // ------------------------------------------------------ MODIFICAR Y QUITAR

    @Test
    @DisplayName("PUT reemplaza la cantidad y recalcula el total")
    void actualizarCantidadReemplaza() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 5))));

        mockMvc.perform(autenticado(put("/api/carrito/" + id() + "/items/" + yerba.getIdProducto())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cantidad": 2}""")))
                .andExpect(status().isOk())
                // Reemplaza: queda en 2, no en 7.
                .andExpect(jsonPath("$.detalles[0].cantidad").value(2))
                .andExpect(jsonPath("$.sumaTotal").value(2000.00));
    }

    @Test
    @DisplayName("Modificar una linea que no esta en el carrito devuelve 404")
    void lineaInexistente() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 1))));

        mockMvc.perform(autenticado(put("/api/carrito/" + id() + "/items/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cantidad": 2}""")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje")
                        .value("El producto 999999 no esta en el carrito"));
    }

    @Test
    @DisplayName("Quitar una linea la borra de la base y recalcula el total")
    void quitarLinea() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        Producto azucar = producto("Azucar IT", "500.00", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 2))));
        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(azucar.getIdProducto(), 2))));

        mockMvc.perform(autenticado(delete("/api/carrito/" + id() + "/items/" + yerba.getIdProducto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles.length()").value(1))
                .andExpect(jsonPath("$.detalles[0].nombreProducto").value("Azucar IT"))
                .andExpect(jsonPath("$.sumaTotal").value(1000.00));
    }

    @Test
    @DisplayName("Vaciar deja el carrito en cero pero conserva la entidad")
    void vaciarConservaElCarrito() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 3))));

        Integer idCarrito = carritoRepository.findByUsuario_IdUsuario(id())
                .orElseThrow().getIdCarrito();

        mockMvc.perform(autenticado(delete("/api/carrito/" + id())))
                .andExpect(status().isNoContent());

        mockMvc.perform(autenticado(get("/api/carrito/" + id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles").isEmpty())
                .andExpect(jsonPath("$.sumaTotal").value(0.00));

        assertTrue(carritoRepository.findById(idCarrito).isPresent(),
                "El carrito se vacia, no se borra: el usuario lo reutiliza");
    }

    @Test
    @DisplayName("El mismo usuario nunca termina con dos carritos")
    void unCarritoActivoPorUsuario() throws Exception {
        Producto yerba = producto("Yerba IT", "1000.00", 10);
        Producto azucar = producto("Azucar IT", "500.00", 10);

        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(yerba.getIdProducto(), 1))));
        mockMvc.perform(autenticado(delete("/api/carrito/" + id())));
        mockMvc.perform(autenticado(post("/api/carrito/" + id() + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(agregar(azucar.getIdProducto(), 1))));

        assertEquals(1, carritoRepository.findAll().stream()
                        .filter(c -> c.getUsuario().getIdUsuario().equals(id()))
                        .count(),
                "Tras vaciar y volver a agregar, debe seguir habiendo un solo carrito");
    }
}
