package com.tpo.almacen.exception;

/**
 * Se pidio algo que no existe: un producto, un usuario, un carrito.
 *
 * <p>La traduce a HTTP 404 el {@link ManejadorGlobalErrores}. Esta clase no
 * menciona HTTP en ningun lado.</p>
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }

    /**
     * Atajo para el caso habitual, que arma un mensaje uniforme.
     *
     * <p>Ejemplo: {@code new RecursoNoEncontradoException("Producto", 42)}
     * produce "No existe Producto con id 42".</p>
     */
    public RecursoNoEncontradoException(String entidad, Object id) {
        super("No existe " + entidad + " con id " + id);
    }
}
