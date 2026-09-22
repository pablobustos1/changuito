package com.tpo.almacen.exception;

import com.tpo.almacen.dto.request.AgregarAlCarritoRequest;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifica que cada excepcion salga con el codigo HTTP y el cuerpo correctos.
 *
 * <p>Usa un controller de prueba que lo unico que hace es lanzar excepciones, y
 * un MockMvc en modo standalone: sin base de datos, sin contexto de Spring
 * completo, solo la cadena Controller -> advice -> respuesta.</p>
 */
class ManejadorGlobalErroresTest {

    private MockMvc mockMvc;

    /** Controller que existe solo para este test: cada endpoint lanza una excepcion. */
    @RestController
    @RequestMapping("/prueba")
    static class ControllerDePrueba {

        @GetMapping("/no-encontrado")
        void noEncontrado() {
            throw new RecursoNoEncontradoException("Producto", 42);
        }

        @GetMapping("/regla")
        void regla() {
            throw new ReglaNegocioException("El carrito esta vacio");
        }

        @GetMapping("/sin-stock")
        void sinStock() {
            throw new StockInsuficienteException("Yerba", 10, 3);
        }

        @GetMapping("/explota")
        void explota() {
            throw new IllegalStateException("detalle interno que no debe salir");
        }

        @GetMapping("/numero/{id}")
        void porId(@PathVariable Integer id) {
            // Nunca se llega: el 400 lo produce la conversion del parametro.
        }

        @PostMapping("/validado")
        void validado(@Valid @RequestBody AgregarAlCarritoRequest body) {
            // Nunca se llega si el cuerpo es invalido.
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ControllerDePrueba())
                .setControllerAdvice(new ManejadorGlobalErrores())
                .build();
    }

    @Test
    @DisplayName("Recurso inexistente devuelve 404 con el mensaje armado")
    void devuelve404() throws Exception {
        mockMvc.perform(get("/prueba/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.mensaje").value("No existe Producto con id 42"))
                .andExpect(jsonPath("$.path").value("/prueba/no-encontrado"))
                .andExpect(jsonPath("$.timestamp").exists())
                // Sin errores de campo, la clave no debe aparecer en el JSON.
                .andExpect(jsonPath("$.errores").doesNotExist());
    }

    @Test
    @DisplayName("Regla de negocio violada devuelve 409")
    void devuelve409() throws Exception {
        mockMvc.perform(get("/prueba/regla"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensaje").value("El carrito esta vacio"));
    }

    @Test
    @DisplayName("Stock insuficiente devuelve 409 con los numeros desglosados")
    void stockInsuficienteDesglosado() throws Exception {
        mockMvc.perform(get("/prueba/sin-stock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.producto").value("Yerba"))
                .andExpect(jsonPath("$.errores.solicitado").value("10"))
                .andExpect(jsonPath("$.errores.disponible").value("3"))
                .andExpect(jsonPath("$.errores.faltante").value("7"));
    }

    @Test
    @DisplayName("Cuerpo invalido devuelve 400 con el detalle por campo")
    void validacionDevuelve400ConCampos() throws Exception {
        mockMvc.perform(post("/prueba/validado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idProducto\": null, \"cantidad\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errores.idProducto").value("El producto es obligatorio"))
                .andExpect(jsonPath("$.errores.cantidad").value("La cantidad debe ser al menos 1"));
    }

    @Test
    @DisplayName("JSON roto devuelve 400 y no 500")
    void jsonRotoDevuelve400() throws Exception {
        mockMvc.perform(post("/prueba/validado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Parametro con tipo equivocado devuelve 400 nombrando el campo")
    void tipoEquivocadoDevuelve400() throws Exception {
        mockMvc.perform(get("/prueba/numero/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parametro 'id' debe ser de tipo Integer"));
    }

    @Test
    @DisplayName("Un error inesperado devuelve 500 sin filtrar detalles internos")
    void errorInesperadoNoFiltraDetalles() throws Exception {
        mockMvc.perform(get("/prueba/explota"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.mensaje")
                        .value("Ocurrio un error inesperado en el servidor"))
                .andExpect(content().string(
                        org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers.containsString("detalle interno"))));
    }
}
