package com.tpo.almacen.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tpo.almacen.repository.UsuarioRepository;
import com.tpo.almacen.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Test de integracion del registro y el login. Requiere MySQL andando. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UsuarioYLoginIT {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JwtService jwtService;

    private static final String REGISTRO = """
            {"nombre": "Ana", "apellido": "Perez", "email": "ana.it@mail.com",
             "telefono": "1155550000", "contrasena": "secreto123"}""";

    private void registrarAna() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated());
    }

    /** Token de un Administrador que no existe como fila: alcanza para el rol, no hace falta persistirlo. */
    private MockHttpServletRequestBuilder comoAdministrador(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + jwtService.generar(-1, "Administrador"));
    }

    @Test
    @DisplayName("POST /usuarios registra con rol Cliente y devuelve 201")
    void registraClientePorDefecto() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.idUsuario").exists())
                .andExpect(jsonPath("$.email").value("ana.it@mail.com"))
                // El rol lo fija el servidor, no viene en la peticion.
                .andExpect(jsonPath("$.rol").value("Cliente"));
    }

    @Test
    @DisplayName("La respuesta del registro no contiene la contrasena por ningun lado")
    void laRespuestaNoTraeLaContrasena() throws Exception {
        String respuesta = mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andReturn().getResponse().getContentAsString();

        assertFalse(respuesta.contains("contrasena"),
                "El JSON no debe tener siquiera el campo");
        assertFalse(respuesta.contains("secreto123"),
                "Mucho menos la contrasena en claro");
        assertFalse(respuesta.contains("$2a$"),
                "Ni el hash BCrypt");
    }

    @Test
    @DisplayName("La contrasena se guarda hasheada, nunca en claro")
    void laContrasenaSeGuardaHasheada() throws Exception {
        registrarAna();

        String guardada = usuarioRepository.findByEmail("ana.it@mail.com")
                .orElseThrow().getContrasena();

        assertNotEquals("secreto123", guardada, "No debe guardarse en claro");
        assertTrue(guardada.startsWith("$2a$"), "Debe ser un hash BCrypt");
        assertEquals(60, guardada.length(), "Un hash BCrypt ocupa 60 caracteres");
    }

    @Test
    @DisplayName("Registrar dos veces el mismo email devuelve 409")
    void rechazaEmailDuplicado() throws Exception {
        registrarAna();

        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("Ya existe un usuario registrado con el email ana.it@mail.com"));
    }

    @Test
    @DisplayName("POST /usuarios con email invalido devuelve 400")
    void rechazaEmailMalFormado() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Ana", "apellido": "Perez", "email": "no-es-email",
                                 "telefono": "1155550000", "contrasena": "secreto123"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.email")
                        .value("El email no tiene un formato valido"));
    }

    @Test
    @DisplayName("POST /auth/login con credenciales correctas devuelve el usuario")
    void loginCorrecto() throws Exception {
        registrarAna();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "ana.it@mail.com", "contrasena": "secreto123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.email").value("ana.it@mail.com"))
                .andExpect(jsonPath("$.usuario.nombre").value("Ana"))
                .andExpect(jsonPath("$.usuario.rol").value("Cliente"))
                .andExpect(jsonPath("$.token").exists());
    }

    @Test
    @DisplayName("Contrasena incorrecta y email inexistente dan el mismo 401")
    void losDosFallosDanElMismoError() throws Exception {
        registrarAna();

        String conPasswordMala = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "ana.it@mail.com", "contrasena": "equivocada"}"""))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String conEmailInexistente = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "nadie.it@mail.com", "contrasena": "secreto123"}"""))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        // Si los mensajes difirieran, se podria averiguar que emails existen.
        assertEquals(json.readTree(conPasswordMala).get("mensaje").asText(),
                     json.readTree(conEmailInexistente).get("mensaje").asText(),
                     "Los dos caminos de fallo deben ser indistinguibles");
    }

    @Test
    @DisplayName("GET /usuarios nunca expone contrasenas")
    void elListadoNoExponeContrasenas() throws Exception {
        registrarAna();

        String respuesta = mockMvc.perform(comoAdministrador(get("/api/usuarios")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertFalse(respuesta.contains("contrasena"));
        assertFalse(respuesta.contains("$2a$"));
    }

    @Test
    @DisplayName("GET /usuarios/{id} inexistente devuelve 404")
    void usuarioInexistente() throws Exception {
        // El id 999999 no es ni el propio ni hay sesion admin salvo que se mande
        // el token de Administrador: sin el, el chequeo de propiedad daria 403
        // antes de llegar al 404 real del servicio.
        mockMvc.perform(comoAdministrador(get("/api/usuarios/999999")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe Usuario con id 999999"));
    }
}
