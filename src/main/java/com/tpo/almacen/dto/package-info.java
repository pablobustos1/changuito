/**
 * Objetos de transferencia de datos — patron <b>DTO</b>.
 *
 * <p>Un DTO es una foto de los datos, armada para viajar por la API. No es una
 * entidad: no esta atado a la base, no tiene identidad de persistencia y no
 * cambia despues de construido.</p>
 *
 * <h2>Por que no se exponen las entidades directamente</h2>
 * <ol>
 *   <li><b>Para no filtrar datos.</b> {@code Usuario} tiene el hash de la
 *       contrasena. {@code UsuarioDTO} no. Aunque este hasheado, un hash no
 *       sale por una API.</li>
 *   <li><b>Para no romper con el lazy-loading.</b> La aplicacion corre con
 *       {@code spring.jpa.open-in-view=false}: la sesion de Hibernate se cierra
 *       al salir del Service. Serializar ahi una entidad con relaciones LAZY sin
 *       resolver falla. El DTO se arma dentro del Service, con la sesion abierta,
 *       y lo que sale es un objeto plano y completo.</li>
 *   <li><b>Para desacoplar el contrato de la API del modelo.</b> Renombrar un
 *       atributo de una entidad no deberia cambiarle el JSON al cliente. Con DTOs
 *       de por medio, el contrato se mueve solo si se decide moverlo.</li>
 * </ol>
 *
 * <h2>Por que son records y las entidades son clases</h2>
 * <p>Las entidades tienen que ser clases mutables con constructor sin argumentos:
 * Hibernate las instancia por reflexion y las va poblando. Un DTO es lo
 * contrario — se construye una vez, ya completo, y nadie deberia poder
 * modificarlo despues. El {@code record} da exactamente eso: campos finales,
 * constructor canonico, {@code equals}, {@code hashCode} y {@code toString}
 * generados, y ningun setter.</p>
 *
 * <h2>desdeEntidad</h2>
 * <p>Cada DTO de salida expone un metodo estatico {@code desdeEntidad(...)}
 * (DISENO.md §5.2) que concentra la conversion en un solo lugar. Si estuviera
 * repetida en cada Service, un cambio en el DTO obligaria a tocar todos.</p>
 *
 * <h2>Entrada y salida</h2>
 * <p>Los seis DTO que lista DISENO.md §5.2 son de <b>salida</b>: lo que la API
 * devuelve. Para lo que la API <b>recibe</b> estan los {@code XxxRequest} del
 * subpaquete {@code request}, que son los que llevan las anotaciones de Bean
 * Validation. Separarlos importa: los datos que entran no tienen id, pueden
 * venir incompletos y hay que desconfiar de ellos; los que salen ya estan
 * validados y persistidos.</p>
 */
package com.tpo.almacen.dto;
