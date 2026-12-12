package com.tpo.almacen.exception;

/**
 * 401 — la operacion requiere sesion y no hay una valida.
 *
 * <p>Distinta de {@link CredencialesInvalidasException}: esa es "el email o
 * la contrasena que mandaste al loguearte estan mal"; esta es "no mandaste un
 * token, o el que mandaste no es valido o ya vencio". Las dos dan 401 porque
 * el significado es el mismo ("no se quien sos"), pero el mensaje que le
 * llega al cliente es distinto segun el caso.</p>
 */
public class SesionInvalidaException extends RuntimeException {
    public SesionInvalidaException(String mensaje) {
        super(mensaje);
    }
}
