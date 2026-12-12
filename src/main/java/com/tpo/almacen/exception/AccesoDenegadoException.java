package com.tpo.almacen.exception;

/**
 * 403 — hay una sesion valida, pero no alcanza para esta operacion.
 *
 * <p>Dos casos la generan: el rol no es el que la operacion exige
 * (por ejemplo, un Cliente dando de alta un producto), o la operacion es
 * sobre un recurso de otra cuenta (por ejemplo, el carrito o el historial de
 * otro usuario) y quien pide no es ni el dueno ni un Administrador.</p>
 */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
