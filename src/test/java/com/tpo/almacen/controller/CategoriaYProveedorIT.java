package com.tpo.almacen.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tpo.almacen.model.Categoria;
import com.tpo.almacen.model.Producto;
import com.tpo.almacen.repository.CategoriaRepository;
import com.tpo.almacen.repository.ProductoRepository;
import com.tpo.almacen.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test de integracion de los endpoints de categorias y proveedores.
 *
 * <p>Levanta el contexto completo de Spring y pega contra la base real: es el
 * primer punto del proyecto donde los repositories ejecutan consultas de verdad
 * y no solo se validan sus nombres al arrancar.</p>
 *
 * <p><b>Requiere MySQL corriendo</b> con el esquema de {@code schema_almacen.sql}
 * cargado. {@code @Transactional} hace que cada test se revierta al terminar,
 * asi que no deja datos atras.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoriaYProveedorIT {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private JwtService jwtService;

    private String cuerpo(Object o) throws Exception {
        return json.writeValueAsString(o);
    }

    /** Token de un Administrador que no existe como fila: alcanza para el rol, no hace falta persistirlo. */
    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + jwtService.generar(-1, "Administrador"));
    }

    // ---------------------------------------------------------------- CATEGORIA

    @Test
    @DisplayName("POST /categorias crea y devuelve 201 con Location")
    void creaCategoria() throws Exception {
        mockMvc.perform(admin(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Bebidas IT", "detalle": "Gaseosas y aguas"}""")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.idCategoria").exists())
                .andExpect(jsonPath("$.nombre").value("Bebidas IT"));
    }

    @Test
    @DisplayName("POST /categorias con nombre repetido devuelve 409")
    void rechazaCategoriaDuplicada() throws Exception {
        categoriaRepository.save(new Categoria("Limpieza IT", "Articulos de limpieza"));

        mockMvc.perform(admin(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "limpieza it", "detalle": "otro detalle"}""")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("Ya existe una categoria con el nombre 'limpieza it'"));
    }

    @Test
    @DisplayName("POST /categorias sin nombre devuelve 400 detallando el campo")
    void rechazaCategoriaInvalida() throws Exception {
        mockMvc.perform(admin(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "   ", "detalle": ""}""")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.errores.detalle").value("El detalle es obligatorio"));
    }

    @Test
    @DisplayName("GET /categorias/{id} inexistente devuelve 404")
    void categoriaInexistente() throws Exception {
        mockMvc.perform(get("/api/categorias/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe Categoria con id 999999"));
    }

    @Test
    @DisplayName("DELETE /categorias/{id} con productos asignados devuelve 409")
    void noBorraCategoriaEnUso() throws Exception {
        Categoria categoria = categoriaRepository.save(
                new Categoria("EnUso IT", "Categoria con productos"));
        productoRepository.save(new Producto(
                "Producto IT", "detalle", new BigDecimal("100.00"), 5, categoria));

        mockMvc.perform(admin(delete("/api/categorias/" + categoria.getIdCategoria())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("tiene productos asignados")));
    }

    @Test
    @DisplayName("DELETE /categorias/{id} sin productos devuelve 204")
    void borraCategoriaLibre() throws Exception {
        Categoria categoria = categoriaRepository.save(
                new Categoria("Libre IT", "Sin productos"));

        mockMvc.perform(admin(delete("/api/categorias/" + categoria.getIdCategoria())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/categorias/" + categoria.getIdCategoria()))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------------------- PROVEEDOR

    @Test
    @DisplayName("Ciclo completo del proveedor: alta, consulta, modificacion, baja y reactivacion")
    void cicloCompletoDeProveedor() throws Exception {
        // ALTA
        String respuesta = mockMvc.perform(admin(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Distribuidora IT", "direccion": "Calle 1",
                                 "telefono": "1144440000"}""")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activo").value(true))
                .andReturn().getResponse().getContentAsString();

        int id = json.readTree(respuesta).get("idProveedor").asInt();

        // CONSULTA
        mockMvc.perform(admin(get("/api/proveedores/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Distribuidora IT"));

        // MODIFICACION
        mockMvc.perform(admin(put("/api/proveedores/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Distribuidora IT", "direccion": "Calle 2 renovada",
                                 "telefono": "1155550000"}""")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Calle 2 renovada"));

        // BAJA LOGICA
        mockMvc.perform(admin(delete("/api/proveedores/" + id)))
                .andExpect(status().isNoContent());

        // Sigue existiendo, pero inactivo: la fila no se borro.
        mockMvc.perform(admin(get("/api/proveedores/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        // No aparece en el listado por defecto...
        mockMvc.perform(admin(get("/api/proveedores")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idProveedor == " + id + ")]")
                        .isEmpty());

        // ...pero si cuando se piden los inactivos.
        mockMvc.perform(admin(get("/api/proveedores").param("incluirInactivos", "true")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idProveedor == " + id + ")]")
                        .isNotEmpty());

        // REACTIVACION
        mockMvc.perform(admin(patch("/api/proveedores/" + id + "/activar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    @DisplayName("Dar de baja dos veces el mismo proveedor devuelve 409")
    void noSePuedeDarDeBajaDosVeces() throws Exception {
        String respuesta = mockMvc.perform(admin(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Doble Baja IT", "direccion": "Calle 3",
                                 "telefono": "1166660000"}""")))
                .andReturn().getResponse().getContentAsString();
        int id = json.readTree(respuesta).get("idProveedor").asInt();

        mockMvc.perform(admin(delete("/api/proveedores/" + id))).andExpect(status().isNoContent());

        mockMvc.perform(admin(delete("/api/proveedores/" + id)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("ya esta dado de baja")));
    }

    @Test
    @DisplayName("Alta de un proveedor con nombre dado de baja sugiere reactivarlo")
    void sugiereReactivarEnLugarDeDuplicar() throws Exception {
        String respuesta = mockMvc.perform(admin(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Revivible IT", "direccion": "Calle 4",
                                 "telefono": "1177770000"}""")))
                .andReturn().getResponse().getContentAsString();
        int id = json.readTree(respuesta).get("idProveedor").asInt();

        mockMvc.perform(admin(delete("/api/proveedores/" + id))).andExpect(status().isNoContent());

        mockMvc.perform(admin(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Revivible IT", "direccion": "Otra calle",
                                 "telefono": "1188880000"}""")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("Reactivalo")));
    }

    @Test
    @DisplayName("GET /proveedores/buscar filtra por nombre parcial")
    void buscaPorNombreParcial() throws Exception {
        mockMvc.perform(admin(post("/api/proveedores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nombre": "Lacteos del Sur IT", "direccion": "Calle 5",
                         "telefono": "1199990000"}""")));

        // Se busca por un fragmento propio del proveedor creado aca, y se afirma
        // que aparece en el resultado. No se afirma que sea el primero ni el
        // unico: si la base tiene datos de demostracion cargados puede haber
        // otros proveedores que tambien coincidan, y el test no deberia depender
        // de con que datos se lo corra.
        mockMvc.perform(admin(get("/api/proveedores/buscar").param("nombre", "del sur it")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nombre == 'Lacteos del Sur IT')]").isNotEmpty());

        // Y con un fragmento mas amplio, tambien aparece entre los resultados.
        mockMvc.perform(admin(get("/api/proveedores/buscar").param("nombre", "lacteos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nombre == 'Lacteos del Sur IT')]").isNotEmpty());
    }
}
