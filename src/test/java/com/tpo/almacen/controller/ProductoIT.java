package com.tpo.almacen.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tpo.almacen.exception.StockInsuficienteException;
import com.tpo.almacen.model.Categoria;
import com.tpo.almacen.model.Producto;
import com.tpo.almacen.repository.CategoriaRepository;
import com.tpo.almacen.repository.ProductoRepository;
import com.tpo.almacen.security.JwtService;
import com.tpo.almacen.service.ProductoService;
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

/** Test de integracion del catalogo, el ABM y el stock. Requiere MySQL andando. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductoIT {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private ProductoService productoService;
    @Autowired private JwtService jwtService;

    private Categoria categoria;

    @BeforeEach
    void prepararCategoria() {
        categoria = categoriaRepository.save(new Categoria("Almacen IT", "Categoria de prueba"));
    }

    private Producto guardar(String nombre, String precio, int stock, boolean disponible) {
        Producto p = new Producto(nombre, "detalle", new BigDecimal(precio), stock, categoria);
        p.setDisponible(disponible);
        return productoRepository.save(p);
    }

    /** Token de un Administrador que no existe como fila: alcanza para el rol, no hace falta persistirlo. */
    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + jwtService.generar(-1, "Administrador"));
    }

    private String cuerpoProducto(String nombre, String precio, int stock) {
        return """
                {"nombre": "%s", "detalle": "detalle", "precio": %s,
                 "stockActual": %d, "idCategoria": %d}"""
                .formatted(nombre, precio, stock, categoria.getIdCategoria());
    }

    // ---------------------------------------------------------------- CATALOGO

    @Test
    @DisplayName("El catalogo muestra solo los disponibles")
    void catalogoOcultaNoDisponibles() throws Exception {
        guardar("Visible IT", "100.00", 10, true);
        guardar("Oculto IT", "200.00", 10, false);

        String respuesta = mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(respuesta.contains("Visible IT"));
        assertFalse(respuesta.contains("Oculto IT"),
                "Un producto dado de baja no debe aparecer en el catalogo");
    }

    @Test
    @DisplayName("El listado del administrador incluye los dados de baja")
    void adminVeTodos() throws Exception {
        guardar("Visible IT", "100.00", 10, true);
        guardar("Oculto IT", "200.00", 10, false);

        String respuesta = mockMvc.perform(admin(get("/api/productos/todos")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(respuesta.contains("Visible IT"));
        assertTrue(respuesta.contains("Oculto IT"));
    }

    @Test
    @DisplayName("El catalogo filtra por categoria y aplana su nombre en el DTO")
    void catalogoFiltraPorCategoria() throws Exception {
        guardar("DeEstaCategoria IT", "100.00", 10, true);

        mockMvc.perform(get("/api/productos").param("idCategoria",
                        String.valueOf(categoria.getIdCategoria())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("DeEstaCategoria IT"))
                .andExpect(jsonPath("$[0].nombreCategoria").value("Almacen IT"));
    }

    @Test
    @DisplayName("Filtrar por una categoria inexistente devuelve 404")
    void categoriaInexistenteEnFiltro() throws Exception {
        mockMvc.perform(get("/api/productos").param("idCategoria", "999999"))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------------------------- ABM

    @Test
    @DisplayName("POST /productos crea con 201 y queda disponible")
    void creaProducto() throws Exception {
        mockMvc.perform(admin(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoProducto("Yerba IT", "3500.50", 20))))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.nombre").value("Yerba IT"))
                .andExpect(jsonPath("$.stockActual").value(20))
                .andExpect(jsonPath("$.disponible").value(true))
                .andExpect(jsonPath("$.nombreCategoria").value("Almacen IT"));
    }

    @Test
    @DisplayName("Un producto creado con stock 0 nace no disponible")
    void productoSinStockNaceOculto() throws Exception {
        mockMvc.perform(admin(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoProducto("SinStock IT", "100.00", 0))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.disponible").value(false));
    }

    @Test
    @DisplayName("POST /productos con precio cero devuelve 400")
    void rechazaPrecioInvalido() throws Exception {
        mockMvc.perform(admin(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoProducto("Gratis IT", "0.00", 5))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.precio").value("El precio debe ser mayor a cero"));
    }

    @Test
    @DisplayName("POST /productos con categoria inexistente devuelve 404")
    void rechazaCategoriaInexistente() throws Exception {
        mockMvc.perform(admin(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Huerfano IT", "detalle": "d", "precio": 100.00,
                                 "stockActual": 5, "idCategoria": 999999}""")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe Categoria con id 999999"));
    }

    @Test
    @DisplayName("PUT sobre un producto desactivado devuelve 409")
    void rechazaModificarUnProductoDesactivado() throws Exception {
        Producto desactivado = guardar("Desactivado IT", "100.00", 5, false);

        mockMvc.perform(admin(put("/api/productos/" + desactivado.getIdProducto())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoProducto("Renombrado IT", "150.00", 5))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("desactivado")));

        Producto sinCambios = productoRepository.findById(desactivado.getIdProducto()).orElseThrow();
        assertEquals("Desactivado IT", sinCambios.getNombre(), "No debe haberse modificado");
    }

    @Test
    @DisplayName("PUT ignora el stock enviado: solo cambia por eventos de negocio")
    void actualizarIgnoraElStock() throws Exception {
        Producto producto = guardar("Original IT", "100.00", 7, true);

        mockMvc.perform(admin(put("/api/productos/" + producto.getIdProducto())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoProducto("Renombrado IT", "150.00", 9999))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Renombrado IT"))
                .andExpect(jsonPath("$.precio").value(150.00))
                // El 9999 del cuerpo se descarto.
                .andExpect(jsonPath("$.stockActual").value(7));
    }

    // -------------------------------------------------------------- BAJA Y ALTA

    @Test
    @DisplayName("DELETE es baja logica: desaparece del catalogo pero la fila sigue")
    void bajaLogica() throws Exception {
        Producto producto = guardar("ABorrar IT", "100.00", 10, true);
        int id = producto.getIdProducto();

        mockMvc.perform(admin(delete("/api/productos/" + id))).andExpect(status().isNoContent());

        // La fila sigue existiendo.
        mockMvc.perform(get("/api/productos/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(false));

        assertTrue(productoRepository.findById(id).isPresent(),
                "La baja logica no debe borrar la fila");

        // Pero ya no esta en el catalogo.
        String catalogo = mockMvc.perform(get("/api/productos"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(catalogo.contains("ABorrar IT"));
    }

    @Test
    @DisplayName("Reactivar un producto sin stock devuelve 409")
    void noSePublicaSinStock() throws Exception {
        Producto agotado = guardar("Agotado IT", "100.00", 0, false);

        mockMvc.perform(admin(patch("/api/productos/" + agotado.getIdProducto() + "/activar")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("no tiene stock")));
    }

    @Test
    @DisplayName("Reactivar un producto con stock lo devuelve al catalogo")
    void reactivaConStock() throws Exception {
        Producto producto = guardar("Vuelve IT", "100.00", 4, false);

        mockMvc.perform(admin(patch("/api/productos/" + producto.getIdProducto() + "/activar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(true));
    }

    // ------------------------------------------------------------------- STOCK

    @Test
    @DisplayName("GET /productos/stock filtra por umbral, de menor a mayor")
    void vistaDeStock() throws Exception {
        guardar("Agotado IT", "100.00", 0, false);
        guardar("Poquito IT", "100.00", 2, true);
        guardar("DeSobra IT", "100.00", 500, true);

        String conUmbral3 = mockMvc.perform(admin(get("/api/productos/stock").param("umbral", "3")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockActual").value(0))
                .andReturn().getResponse().getContentAsString();

        assertTrue(conUmbral3.contains("Agotado IT"));
        assertTrue(conUmbral3.contains("Poquito IT"));
        assertFalse(conUmbral3.contains("DeSobra IT"));
    }

    @Test
    @DisplayName("descontarStock hasta cero despublica el producto")
    void alLlegarACeroSeDespublica() {
        Producto producto = guardar("SeAgota IT", "100.00", 3, true);

        productoService.descontarStock(producto, 3);

        Producto recargado = productoRepository.findById(producto.getIdProducto()).orElseThrow();
        assertEquals(0, recargado.getStockActual());
        assertFalse(recargado.getDisponible(),
                "Al llegar a cero el producto deja de poder comprarse");
    }

    @Test
    @DisplayName("descontarStock deja el producto publicado si queda stock")
    void quedandoStockSigueDisponible() {
        Producto producto = guardar("Queda IT", "100.00", 10, true);

        productoService.descontarStock(producto, 4);

        Producto recargado = productoRepository.findById(producto.getIdProducto()).orElseThrow();
        assertEquals(6, recargado.getStockActual());
        assertTrue(recargado.getDisponible());
    }

    @Test
    @DisplayName("descontarStock rechaza pedir mas de lo que hay y no toca el stock")
    void elStockNuncaQuedaNegativo() {
        Producto producto = guardar("Escaso IT", "100.00", 3, true);

        StockInsuficienteException error = assertThrows(StockInsuficienteException.class,
                () -> productoService.descontarStock(producto, 5));

        assertEquals("Escaso IT", error.getNombreProducto());
        assertEquals(5, error.getSolicitado());
        assertEquals(3, error.getDisponible());
        assertEquals(2, error.getFaltante());

        Producto recargado = productoRepository.findById(producto.getIdProducto()).orElseThrow();
        assertEquals(3, recargado.getStockActual(), "El stock no debe haberse tocado");
    }
}
