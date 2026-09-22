package com.tpo.almacen.exception;

/**
 * No hay unidades suficientes de un producto para lo que se quiere hacer.
 *
 * <p>Extiende {@link ReglaNegocioException} porque es un caso particular de
 * regla de negocio violada, pero guarda los numeros por separado en vez de
 * enterrarlos en el texto del mensaje: asi el menu de consola puede armar su
 * propio mensaje y un front-end podria ofrecer "llevar solo las {@code N}
 * disponibles" sin tener que parsear una cadena.</p>
 *
 * <p>Corresponde a la regla "stock nunca negativo" de
 * {@code CONTEXTO_NEGOCIO.md} §6: antes de descontar, se valida que la cantidad
 * solicitada no supere el stock actual.</p>
 */
public class StockInsuficienteException extends ReglaNegocioException {

    private final String nombreProducto;
    private final int solicitado;
    private final int disponible;

    public StockInsuficienteException(String nombreProducto, int solicitado, int disponible) {
        super("Stock insuficiente de '" + nombreProducto + "': se solicitaron "
                + solicitado + " unidades y hay " + disponible + " disponibles");
        this.nombreProducto = nombreProducto;
        this.solicitado = solicitado;
        this.disponible = disponible;
    }

    public String getNombreProducto() { return nombreProducto; }

    public int getSolicitado() { return solicitado; }

    public int getDisponible() { return disponible; }

    /** Cuantas unidades faltan para poder cumplir el pedido. */
    public int getFaltante() { return solicitado - disponible; }
}
