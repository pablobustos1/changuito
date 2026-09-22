/**
 * Capa de acceso a datos — patron <b>Repository</b>.
 *
 * <p>Cada interfaz de este paquete extiende {@code JpaRepository<Entidad, Integer>}
 * y con eso hereda el CRUD completo sin escribir una linea:
 * {@code save}, {@code findById}, {@code findAll}, {@code deleteById},
 * {@code count}, {@code existsById}, mas paginacion y ordenamiento.</p>
 *
 * <h2>Repository, no DAO</h2>
 * <p>Son dos soluciones al mismo problema —abstraer el acceso a datos— pero de
 * epocas distintas. El DAO clasico es una interfaz con su implementacion
 * escrita a mano, armando {@code PreparedStatement} y recorriendo un
 * {@code ResultSet}. Repository es como Spring Data JPA resuelve lo mismo
 * apoyandose en el ORM: no hay clase {@code XxxDAOImpl} en este proyecto porque
 * la implementacion la genera Spring en tiempo de ejecucion, por proxy, a partir
 * de la interfaz (DISENO.md §1).</p>
 *
 * <h2>Query methods</h2>
 * <p>Ademas del CRUD heredado, cada interfaz declara los metodos de consulta que
 * necesitan sus Services. Spring Data deriva el SQL del <em>nombre</em> del
 * metodo: {@code findByDisponibleTrue()} se convierte en
 * {@code WHERE disponible = true}. El guion bajo en
 * {@code findByCategoria_IdCategoria} navega la relacion — de Producto a
 * Categoria y de ahi a su clave— y se traduce en un JOIN.</p>
 *
 * <p>Si un nombre no se puede interpretar, la aplicacion <b>no arranca</b>: el
 * error aparece al levantar el contexto, no cuando un usuario llama al endpoint.</p>
 *
 * <h2>Por que existe esta capa</h2>
 * <p>Los Services dependen de estas interfaces, no de una implementacion
 * concreta con SQL adentro. Esa es la inversion de dependencias (DIP): si
 * manana se cambia de motor de base de datos, lo que cambia es la
 * configuracion del dialecto, no la logica de negocio. Sin esta capa, cada
 * Service tendria consultas SQL mezcladas con reglas de negocio y no se podria
 * probar ninguna de las dos por separado.</p>
 */
package com.tpo.almacen.repository;
