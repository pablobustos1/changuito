/**
 * Capa de comunicacion: endpoints REST.
 *
 * <p>Un Controller de este proyecto hace tres cosas y nada mas: recibe la
 * peticion HTTP, delega en un Service, y arma la respuesta con su codigo de
 * estado. No valida reglas de negocio, no consulta repositories y no tiene
 * {@code try/catch} — de los errores se ocupa
 * {@code ManejadorGlobalErrores}.</p>
 *
 * <p>Si la logica viviera aca, quedaria atada al transporte: el menu de consola
 * tendria que reimplementarla y no se podria probar sin levantar un servidor.
 * La API REST y la consola son dos clientes del mismo Service.</p>
 *
 * <h2>Metodos HTTP</h2>
 * <table border="1">
 *   <tr><th>Verbo</th><th>Uso</th><th>Respuesta</th></tr>
 *   <tr><td>GET</td><td>Consultar. No modifica nada</td><td>200, o 404</td></tr>
 *   <tr><td>POST</td><td>Crear. Cada llamada crea un recurso nuevo</td><td>201 + Location</td></tr>
 *   <tr><td>PUT</td><td>Reemplazar uno existente</td><td>200</td></tr>
 *   <tr><td>PATCH</td><td>Modificar parcialmente</td><td>200</td></tr>
 *   <tr><td>DELETE</td><td>Eliminar</td><td>204</td></tr>
 * </table>
 *
 * <p>La diferencia entre POST y PUT no es de forma sino de efecto: POST dos
 * veces crea dos recursos, PUT dos veces con el mismo cuerpo deja el mismo
 * resultado. Por eso el alta es POST y la modificacion es PUT.</p>
 *
 * <p>El 201 incluye la cabecera {@code Location} con la URL del recurso recien
 * creado, para que el cliente no tenga que armarla concatenando el id.</p>
 *
 * <p>El 204 del DELETE significa "hecho, y no hay nada que devolver". Mandar un
 * cuerpo vacio con 200 seria decir lo mismo peor.</p>
 */
package com.tpo.almacen.controller;
