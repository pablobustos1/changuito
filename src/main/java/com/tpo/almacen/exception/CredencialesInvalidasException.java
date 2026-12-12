package com.tpo.almacen.exception;

/**
 * El email o la contrasena no coinciden con ningun usuario.
 *
 * <p>Se traduce a HTTP 401 Unauthorized: la peticion esta bien formada, pero
 * quien la hace no pudo acreditar quien es.</p>
 *
 * <p><b>El mensaje es deliberadamente vago.</b> No distingue entre "ese email no
 * existe" y "la contrasena es incorrecta". Si lo hiciera, cualquiera podria
 * averiguar que direcciones estan registradas probando emails y mirando cual de
 * los dos errores vuelve.</p>
 */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException() {
        super("Email o contrasena incorrectos");
    }

    /**
     * Para quien ya sabe de quien es la cuenta (por ejemplo, cambiar la
     * contrasena estando logueado) y solo necesita un mensaje mas puntual que
     * "email o contrasena incorrectos" — no hay email de por medio aca.
     */
    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
