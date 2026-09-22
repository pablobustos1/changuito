/**
 * Manejo de errores de la aplicacion.
 *
 * <h2>Las excepciones no saben que existe HTTP</h2>
 * <p>{@link com.tpo.almacen.exception.RecursoNoEncontradoException} no dice
 * "404" ni conoce la clase {@code HttpStatus}. Dice que un recurso no existe, y
 * punto. La traduccion a un codigo de estado la hace
 * {@link com.tpo.almacen.exception.ManejadorGlobalErrores}, que es el unico
 * lugar del proyecto donde una regla de negocio se convierte en una respuesta
 * HTTP.</p>
 *
 * <p>Eso importa por dos razones. Una de diseno: el Service es logica de
 * negocio y no deberia depender de la tecnologia de transporte. Una practica:
 * esta entrega tiene <b>dos</b> capas de presentacion. El menu de consola
 * captura exactamente las mismas excepciones y las traduce a un mensaje en
 * pantalla en vez de a un codigo de estado. Si las excepciones cargaran un
 * {@code HttpStatus} adentro, la consola estaria arrastrando un concepto que no
 * le sirve para nada.</p>
 *
 * <h2>Ningun try/catch en los Controllers</h2>
 * <p>El {@code @RestControllerAdvice} intercepta cualquier excepcion que suba
 * desde cualquier Controller. Los metodos de los Controllers escriben el camino
 * feliz y nada mas: sin el advice, cada uno repetiria el mismo bloque de
 * captura y tarde o temprano dos endpoints responderian distinto ante el mismo
 * error.</p>
 *
 * <h2>Formato unico de error</h2>
 * <p>Todos los errores salen como {@link com.tpo.almacen.exception.ErrorResponse},
 * con la misma forma. Un cliente puede parsear cualquier error sin averiguar
 * primero cual fue.</p>
 *
 * <p>Nota: {@code DISENO.md} §6 no lista este paquete. Se agrega porque la
 * consigna exige manejo de errores y validacion de datos (requerimientos 8 y 9).
 * Es infraestructura, no un patron de diseno ni una entidad del dominio.</p>
 */
package com.tpo.almacen.exception;
