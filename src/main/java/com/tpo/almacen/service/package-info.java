/**
 * Capa de logica de negocio.
 *
 * <p>Es donde viven las reglas del dominio. Un Service no sabe que existe HTTP
 * ni que existe una consola: recibe datos, aplica reglas, usa los repositories y
 * devuelve entidades o DTO. Lanza excepciones del paquete
 * {@code exception} cuando una regla no se cumple, sin decidir que codigo de
 * estado corresponde.</p>
 *
 * <p>Esa independencia es lo que permite que la misma logica atienda dos capas
 * de presentacion distintas —la API REST y el menu de consola— sin duplicar una
 * sola regla.</p>
 *
 * <h2>Por que la logica no va en el Controller</h2>
 * <p>Si estuviera ahi, cada regla quedaria atada al transporte: el menu de
 * consola tendria que reimplementarla, no se podria probar sin levantar un
 * servidor web, y dos endpoints que tocan la misma entidad terminarian
 * validando distinto. El Controller traduce HTTP y nada mas.</p>
 *
 * <h2>Transacciones</h2>
 * <p>Los Services llevan {@code @Transactional}: la unidad de trabajo es la
 * operacion de negocio completa, no cada consulta suelta. Si una operacion toca
 * varias tablas y algo falla en el medio, se deshace todo. Los metodos que solo
 * leen usan {@code readOnly = true}, que le ahorra a Hibernate el control de
 * cambios sobre las entidades cargadas.</p>
 *
 * <p>La transaccion tambien define hasta donde se pueden resolver las
 * relaciones LAZY: con {@code open-in-view=false}, todo lo que el Controller
 * vaya a necesitar tiene que quedar resuelto antes de que el metodo del Service
 * termine. Por eso los Services que devuelven datos compuestos devuelven DTO ya
 * armados y no entidades.</p>
 */
package com.tpo.almacen.service;
