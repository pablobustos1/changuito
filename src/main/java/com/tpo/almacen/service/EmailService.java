package com.tpo.almacen.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envio de mails. Hoy solo lo usa {@link RestablecerContrasenaService} para el
 * link de recuperacion de contrasena.
 *
 * <p>Configurado via {@code spring.mail.*} (application.properties), apuntado
 * por defecto a un servidor SMTP de prueba local (ej. "npx maildev") para
 * poder probar el flujo sin credenciales reales.</p>
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String frontendUrl;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
    }

    /**
     * Si el servidor SMTP no responde, el pedido de reset no debe devolver un
     * 500: seria una forma indirecta de distinguir "el email existe pero el
     * mail fallo" de "el email no existe" (ambos casos del lado del
     * controller tienen que verse iguales). El fallo queda en el log del
     * servidor para quien opere el sistema, no para quien hizo el pedido.
     */
    public void enviarLinkDeReset(String emailDestino, String token) {
        String link = frontendUrl + "/restablecer-contrasena?token=" + token;

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(emailDestino);
        mensaje.setSubject("Changuito - Restablecer tu contrasena");
        mensaje.setText(
                "Pediste restablecer tu contrasena en Changuito.\n\n"
                        + "Para elegir una nueva, entra a este link (vale por 30 minutos):\n"
                        + link + "\n\n"
                        + "Si no fuiste vos, ignora este mensaje: tu contrasena actual sigue siendo valida.");
        try {
            mailSender.send(mensaje);
        } catch (MailException error) {
            log.error("No se pudo enviar el mail de recuperacion de contrasena", error);
        }
    }
}
