package com.tpo.almacen.controller;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetup;
import com.tpo.almacen.model.TokenResetContrasena;
import com.tpo.almacen.model.Usuario;
import com.tpo.almacen.repository.TokenResetContrasenaRepository;
import com.tpo.almacen.repository.UsuarioRepository;
import com.tpo.almacen.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test de integracion de la recuperacion de contrasena por mail. Requiere
 * MySQL andando, igual que el resto de los IT.
 *
 * <p>El servidor SMTP es {@link GreenMailExtension}: un servidor fake embebido
 * en el propio proceso de test (no un servicio externo), que permite leer el
 * mail que de verdad mando el back-end y extraer el token real del link.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RestablecerContrasenaIT {

    private static final int PUERTO_SMTP_TEST = 3025;

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(new ServerSetup(PUERTO_SMTP_TEST, null, "smtp"))
            .withConfiguration(GreenMailConfiguration.aConfig().withDisabledAuthentication());

    @DynamicPropertySource
    static void mailDeTest(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.port", () -> PUERTO_SMTP_TEST);
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TokenResetContrasenaRepository tokenRepository;
    @Autowired private JwtService jwtService;

    private static final String REGISTRO = """
            {"nombre": "Bruno", "apellido": "Diaz", "email": "bruno.reset@mail.com",
             "telefono": "1155551111", "contrasena": "original123"}""";

    private void registrarBruno() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated());
    }

    private String pedirResetYLeerToken() throws Exception {
        mockMvc.perform(post("/api/auth/olvide-contrasena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "bruno.reset@mail.com"}"""))
                .andExpect(status().isNoContent());

        assertTrue(greenMail.waitForIncomingEmail(1), "El back-end deberia haber mandado el mail");
        String cuerpo = greenMail.getReceivedMessages()[0].getContent().toString();

        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(cuerpo);
        assertTrue(m.find(), "El mail deberia contener el link con el token");
        return m.group(1);
    }

    @Test
    @DisplayName("Pedir el reset manda un mail con un link al token")
    void pedirResetMandaElMail() throws Exception {
        registrarBruno();
        String token = pedirResetYLeerToken();
        assertFalse(token.isBlank());
    }

    @Test
    @DisplayName("Pedir el reset para un email inexistente tambien devuelve 204 (no delata si existe)")
    void pedirResetParaEmailInexistenteNoFalla() throws Exception {
        mockMvc.perform(post("/api/auth/olvide-contrasena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "nadie.reset@mail.com"}"""))
                .andExpect(status().isNoContent());

        assertEquals(0, greenMail.getReceivedMessages().length, "No existe ese usuario: no se manda nada");
    }

    @Test
    @DisplayName("El token nunca se guarda en claro en la base")
    void elTokenSeGuardaHasheado() throws Exception {
        registrarBruno();
        String token = pedirResetYLeerToken();

        Usuario usuario = usuarioRepository.findByEmail("bruno.reset@mail.com").orElseThrow();
        TokenResetContrasena guardado = tokenRepository.findByUsuarioAndUsadoFalse(usuario).get(0);

        assertNotEquals(token, guardado.getTokenHash(), "No debe guardarse el token en claro");
        assertEquals(64, guardado.getTokenHash().length(), "SHA-256 en hexa ocupa 64 caracteres");
    }

    @Test
    @DisplayName("Restablecer con el token valido cambia la contrasena y permite loguearse con la nueva")
    void restablecerConTokenValidoCambiaLaContrasena() throws Exception {
        registrarBruno();
        String token = pedirResetYLeerToken();

        mockMvc.perform(post("/api/auth/restablecer-contrasena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "%s", "contrasenaNueva": "nuevaClave456"}""".formatted(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "bruno.reset@mail.com", "contrasena": "nuevaClave456"}"""))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "bruno.reset@mail.com", "contrasena": "original123"}"""))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un token ya usado no se puede volver a consumir")
    void tokenUsadoNoSeReusa() throws Exception {
        registrarBruno();
        String token = pedirResetYLeerToken();

        mockMvc.perform(post("/api/auth/restablecer-contrasena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "%s", "contrasenaNueva": "nuevaClave456"}""".formatted(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/restablecer-contrasena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "%s", "contrasenaNueva": "otraClave789"}""".formatted(token)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Un token vencido se rechaza")
    void tokenVencidoSeRechaza() throws Exception {
        registrarBruno();
        String token = pedirResetYLeerToken();

        Usuario usuario = usuarioRepository.findByEmail("bruno.reset@mail.com").orElseThrow();
        TokenResetContrasena guardado = tokenRepository.findByUsuarioAndUsadoFalse(usuario).get(0);
        // Se simula el paso del tiempo escribiendo directamente la fecha de
        // vencimiento, en vez de esperar 30 minutos reales dentro del test.
        Field expiracion = TokenResetContrasena.class.getDeclaredField("expiracion");
        expiracion.setAccessible(true);
        expiracion.set(guardado, LocalDateTime.now().minusMinutes(1));
        tokenRepository.save(guardado);

        mockMvc.perform(post("/api/auth/restablecer-contrasena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "%s", "contrasenaNueva": "nuevaClave456"}""".formatted(token)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Un token inventado se rechaza")
    void tokenInventadoSeRechaza() throws Exception {
        mockMvc.perform(post("/api/auth/restablecer-contrasena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "esto-no-existe", "contrasenaNueva": "nuevaClave456"}"""))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Cambiar la contrasena logueado exige la contrasena actual correcta")
    void cambiarContrasenaExigeLaActual() throws Exception {
        registrarBruno();
        Usuario usuario = usuarioRepository.findByEmail("bruno.reset@mail.com").orElseThrow();
        String token = jwtService.generar(usuario.getIdUsuario(), usuario.getRol().getTipo());

        mockMvc.perform(put("/api/usuarios/" + usuario.getIdUsuario() + "/contrasena")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contrasenaActual": "equivocada", "contrasenaNueva": "nuevaClave456"}"""))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/usuarios/" + usuario.getIdUsuario() + "/contrasena")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contrasenaActual": "original123", "contrasenaNueva": "nuevaClave456"}"""))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "bruno.reset@mail.com", "contrasena": "nuevaClave456"}"""))
                .andExpect(status().isOk());
    }
}
