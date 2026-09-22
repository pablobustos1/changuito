/**
 * Capa de presentacion por consola.
 *
 * <p>Es el <b>segundo</b> cliente de la capa de servicios. La API REST es el
 * primero. Los dos consumen exactamente los mismos Services: ni una regla de
 * negocio esta escrita dos veces.</p>
 *
 * <p>Esa es la demostracion mas concreta de por que el proyecto esta dividido
 * en capas. Si la logica viviera en los Controllers, este menu tendria que
 * reimplementarla entera —el calculo del total, la validacion de stock, el
 * congelamiento de precios— y las dos versiones se irian separando con cada
 * cambio.</p>
 *
 * <h2>El paralelo con el manejador de errores</h2>
 * <p>Los Services lanzan excepciones que no saben que existe HTTP. En la API,
 * {@code ManejadorGlobalErrores} las traduce a codigos de estado. Aca se
 * traducen a un mensaje en pantalla. Es la misma excepcion resuelta de dos
 * maneras distintas, y solo es posible porque no lleva un {@code HttpStatus}
 * adentro.</p>
 *
 * <h2>Como se activa</h2>
 * <p>Con el perfil {@code consola}. Sin el, la aplicacion levanta solo como
 * servidor REST. Con el, levanta el servidor <em>y</em> abre el menu: el
 * servidor web corre en sus propios hilos, asi que el menu puede bloquear el
 * hilo principal esperando teclado sin dejar de atender peticiones HTTP.</p>
 *
 * <pre>./mvnw spring-boot:run -Dspring-boot.run.profiles=demo,consola</pre>
 */
package com.tpo.almacen.console;
