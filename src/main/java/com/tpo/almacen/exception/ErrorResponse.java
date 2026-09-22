package com.tpo.almacen.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Cuerpo unico de todas las respuestas de error de la API.
 *
 * <p>Que todos los errores tengan la misma forma permite que un cliente los
 * procese sin averiguar primero de cual se trata.</p>
 *
 * @param mensaje explicacion en lenguaje humano, pensada para mostrarse
 * @param errores mapa campo a mensaje, presente solo cuando falla la validacion
 *        de entrada. {@code @JsonInclude(NON_NULL)} hace que la clave
 *        desaparezca del JSON en el resto de los casos, en vez de aparecer
 *        en null
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String path,
        Map<String, String> errores
) {
    /** Error simple, sin detalle por campo. */
    public static ErrorResponse de(int status, String error, String mensaje, String path) {
        return new ErrorResponse(LocalDateTime.now(), status, error, mensaje, path, null);
    }

    /** Error de validacion, con el detalle de que campo fallo y por que. */
    public static ErrorResponse deValidacion(String path, Map<String, String> errores) {
        return new ErrorResponse(LocalDateTime.now(), 400, "Bad Request",
                "Hay errores de validacion en los datos enviados", path, errores);
    }
}
