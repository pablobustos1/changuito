package com.tpo.almacen.service;

import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.model.TokenResetContrasena;
import com.tpo.almacen.model.Usuario;
import com.tpo.almacen.repository.TokenResetContrasenaRepository;
import com.tpo.almacen.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Recuperacion de contrasena sin sesion, por link enviado al email.
 *
 * <p>El token que viaja por mail es un valor aleatorio de alta entropia
 * (256 bits via {@link SecureRandom}); lo que se guarda en la base es su
 * hash SHA-256, nunca el valor en claro (ver {@link TokenResetContrasena}).
 * Esa misma entropia, junto con ser de un solo uso y expirar, alcanza contra
 * fuerza bruta sin necesitar un contador de intentos aparte.</p>
 */
@Service
public class RestablecerContrasenaService {

    private static final Duration VIGENCIA = Duration.ofMinutes(30);
    private static final Duration VENTANA_REENVIO = Duration.ofSeconds(60);

    private final UsuarioRepository usuarioRepository;
    private final TokenResetContrasenaRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();

    public RestablecerContrasenaService(UsuarioRepository usuarioRepository,
                                        TokenResetContrasenaRepository tokenRepository,
                                        PasswordEncoder passwordEncoder,
                                        EmailService emailService) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    /**
     * Pide el link de recuperacion. Siempre "termina bien" para quien llama,
     * exista o no ese email: decirlo distinto permitiria averiguar que
     * emails estan registrados probando direcciones al azar.
     */
    @Transactional
    public void solicitar(String email) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(email);
        if (usuarioOpt.isEmpty()) {
            return;
        }
        Usuario usuario = usuarioOpt.get();

        Optional<TokenResetContrasena> ultimo = tokenRepository.findFirstByUsuarioOrderByCreadoDesc(usuario);
        if (ultimo.isPresent() && ultimo.get().getCreado().isAfter(LocalDateTime.now().minus(VENTANA_REENVIO))) {
            // Ya se mando uno hace muy poco: se ignora el pedido en silencio,
            // sin tocar el token vigente, para no habilitar un bombardeo de
            // mails reenviando la solicitud una y otra vez.
            return;
        }

        List<TokenResetContrasena> pendientes = tokenRepository.findByUsuarioAndUsadoFalse(usuario);
        pendientes.forEach(t -> t.setUsado(true));
        tokenRepository.saveAll(pendientes);

        String tokenPlano = generarTokenAleatorio();
        TokenResetContrasena token = new TokenResetContrasena(
                hashear(tokenPlano), usuario, LocalDateTime.now().plus(VIGENCIA));
        tokenRepository.save(token);

        emailService.enviarLinkDeReset(usuario.getEmail(), tokenPlano);
    }

    /** Consume el token y fija la contrasena nueva. */
    @Transactional
    public void restablecer(String tokenPlano, String contrasenaNueva) {
        TokenResetContrasena token = tokenRepository.findByTokenHash(hashear(tokenPlano))
                .orElseThrow(() -> new ReglaNegocioException("El link de recuperacion no es valido"));

        if (!token.esValido()) {
            throw new ReglaNegocioException("El link de recuperacion ya fue usado o vencio");
        }

        Usuario usuario = token.getUsuario();
        usuario.setContrasena(passwordEncoder.encode(contrasenaNueva));
        usuarioRepository.save(usuario);

        token.setUsado(true);
        tokenRepository.save(token);
    }

    private String generarTokenAleatorio() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashear(String valor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(valor.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 es parte estandar de toda JVM; no es un caso recuperable.
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }
}
