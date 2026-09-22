/**
 * DTO de <b>entrada</b>: lo que la API y el menu de consola reciben.
 *
 * <p>Estan separados de los DTO de salida a proposito. Lo que entra no tiene
 * id, puede venir incompleto o mal formado, y hay que desconfiar; lo que sale ya
 * paso por el Service y esta persistido. Usar la misma clase para las dos cosas
 * obliga a dejar campos opcionales "por si acaso" y abre la puerta a que un
 * cliente mande un id o un campo que no le corresponde tocar.</p>
 *
 * <h2>Aca vive la validacion</h2>
 * <p>Las anotaciones de Bean Validation ({@code @NotBlank}, {@code @Email},
 * {@code @Min}, {@code @Size}, {@code @DecimalMin}) se declaran sobre estos
 * records. Un {@code @Valid} en el Controller las dispara antes de que el
 * metodo se ejecute: si algo no cumple, la peticion nunca llega al Service.</p>
 *
 * <p>Los limites de {@code @Size} replican los del esquema. Validar antes
 * convierte un error del driver de MySQL, ilegible para el cliente, en un
 * mensaje claro que dice que campo esta mal y por que — que es lo que pide el
 * requerimiento 8 de la consigna.</p>
 *
 * <p>Esto valida la <b>forma</b> del dato. Las reglas de negocio —que haya
 * stock, que el email no este tomado, que el carrito no este vacio— son otra
 * cosa y viven en los Services, porque necesitan consultar el estado del
 * sistema.</p>
 */
package com.tpo.almacen.dto.request;
