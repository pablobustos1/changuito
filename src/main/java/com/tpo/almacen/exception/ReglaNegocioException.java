package com.tpo.almacen.exception;

/**
 * El pedido esta bien formado pero choca con una regla del negocio.
 *
 * <p>Por ejemplo: un email ya registrado, confirmar un carrito vacio, o querer
 * comprar un producto dado de baja. No es un error de sintaxis ni de formato
 * —eso lo ataja Bean Validation antes, con un 400— sino del estado del sistema
 * en ese momento.</p>
 *
 * <p>Se traduce a HTTP 409 Conflict: el servidor entendio la peticion y esta
 * bien escrita, pero no la puede aplicar sobre el estado actual.</p>
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
