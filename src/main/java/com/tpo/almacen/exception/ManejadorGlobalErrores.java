package com.tpo.almacen.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce excepciones a respuestas HTTP. Es el unico punto del proyecto donde
 * un error del dominio se convierte en un codigo de estado.
 *
 * <p>{@code @RestControllerAdvice} intercepta lo que suba desde cualquier
 * {@code @RestController}, asi que ningun Controller necesita
 * {@code try/catch}: escriben el camino feliz y nada mas.</p>
 *
 * <p>Los codigos se eligen por lo que significan, no por costumbre:</p>
 * <ul>
 *   <li><b>400 Bad Request</b> — el pedido esta mal escrito: falta un campo,
 *       el JSON esta roto, un id no es un numero. El cliente tiene que
 *       corregirlo.</li>
 *   <li><b>401 Unauthorized</b> — no se sabe quien pide esto: credenciales de
 *       login invalidas, o falta un token de sesion valido.</li>
 *   <li><b>403 Forbidden</b> — se sabe quien pide esto, pero no puede: le
 *       falta el rol, o el recurso es de otra cuenta.</li>
 *   <li><b>404 Not Found</b> — el pedido esta bien pero el recurso no existe.</li>
 *   <li><b>409 Conflict</b> — el pedido esta bien y el recurso existe, pero la
 *       operacion choca con el estado actual del sistema: no hay stock, el
 *       email ya esta tomado. Repetir la misma peticion mas tarde podria
 *       funcionar; por eso no es un 400.</li>
 *   <li><b>500 Internal Server Error</b> — se rompio algo nuestro. Es el unico
 *       que indica un defecto del servidor y no del pedido.</li>
 * </ul>
 */
@RestControllerAdvice
public class ManejadorGlobalErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    /** 404 — el recurso pedido no existe. */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> noEncontrado(RecursoNoEncontradoException ex,
                                                      HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ErrorResponse.de(404, "Not Found", ex.getMessage(), req.getRequestURI()));
    }

    /**
     * 409 — no hay stock suficiente.
     *
     * <p>Va antes que el handler de {@link ReglaNegocioException} aunque
     * StockInsuficienteException herede de ella: Spring elige siempre el
     * handler mas especifico. Se separa para poder devolver los numeros
     * desglosados, que a un cliente le sirven mas que el texto.</p>
     */
    @ExceptionHandler(StockInsuficienteException.class)
    public ResponseEntity<ErrorResponse> stockInsuficiente(StockInsuficienteException ex,
                                                           HttpServletRequest req) {
        Map<String, String> detalle = new LinkedHashMap<>();
        detalle.put("producto", ex.getNombreProducto());
        detalle.put("solicitado", String.valueOf(ex.getSolicitado()));
        detalle.put("disponible", String.valueOf(ex.getDisponible()));
        detalle.put("faltante", String.valueOf(ex.getFaltante()));

        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(
                java.time.LocalDateTime.now(), 409, "Conflict",
                ex.getMessage(), req.getRequestURI(), detalle));
    }

    /**
     * 401 — las credenciales no son validas.
     *
     * <p>Distinto de 403: 401 es "no se quien sos", 403 seria "se quien sos
     * pero no podes hacer esto".</p>
     */
    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponse> credencialesInvalidas(CredencialesInvalidasException ex,
                                                               HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                ErrorResponse.de(401, "Unauthorized", ex.getMessage(), req.getRequestURI()));
    }

    /** 409 — la operacion choca con una regla de negocio. */
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorResponse> reglaDeNegocio(ReglaNegocioException ex,
                                                        HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ErrorResponse.de(409, "Conflict", ex.getMessage(), req.getRequestURI()));
    }

    /**
     * 401 — la operacion requiere sesion y no hay una valida (falta el
     * token, o el que llego esta vencido o mal formado). Ver
     * {@code com.tpo.almacen.security.ContextoAutenticacion}.
     */
    @ExceptionHandler(SesionInvalidaException.class)
    public ResponseEntity<ErrorResponse> sesionInvalida(SesionInvalidaException ex,
                                                         HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                ErrorResponse.de(401, "Unauthorized", ex.getMessage(), req.getRequestURI()));
    }

    /**
     * 403 — hay sesion, pero el rol o la propiedad del recurso no alcanzan
     * para esta operacion. Distinto de 401: aca si se sabe quien es, solo
     * que no puede hacer esto.
     */
    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<ErrorResponse> accesoDenegado(AccesoDenegadoException ex,
                                                        HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                ErrorResponse.de(403, "Forbidden", ex.getMessage(), req.getRequestURI()));
    }

    /**
     * 400 — fallo la validacion de un {@code @Valid @RequestBody}.
     *
     * <p>Sin este handler, Spring devuelve un objeto enorme con la
     * representacion interna del BindingResult, ilegible para quien consume la
     * API. Aca se reduce a un mapa campo a mensaje.</p>
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacionDeCuerpo(MethodArgumentNotValidException ex,
                                                            HttpServletRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.put(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(ErrorResponse.deValidacion(req.getRequestURI(), errores));
    }

    /** 400 — fallo la validacion de un parametro suelto. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> validacionDeParametro(ConstraintViolationException ex,
                                                               HttpServletRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v ->
                errores.put(v.getPropertyPath().toString(), v.getMessage()));
        return ResponseEntity.badRequest()
                .body(ErrorResponse.deValidacion(req.getRequestURI(), errores));
    }

    /** 400 — el cuerpo no es JSON valido o no se puede convertir. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> cuerpoIlegible(HttpMessageNotReadableException ex,
                                                        HttpServletRequest req) {
        return ResponseEntity.badRequest().body(ErrorResponse.de(400, "Bad Request",
                "El cuerpo de la peticion no es un JSON valido o tiene tipos incorrectos",
                req.getRequestURI()));
    }

    /** 400 — un parametro llego con el tipo equivocado, por ejemplo /productos/abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> tipoIncorrecto(MethodArgumentTypeMismatchException ex,
                                                        HttpServletRequest req) {
        String esperado = ex.getRequiredType() != null
                ? ex.getRequiredType().getSimpleName() : "otro tipo";
        return ResponseEntity.badRequest().body(ErrorResponse.de(400, "Bad Request",
                "El parametro '" + ex.getName() + "' debe ser de tipo " + esperado,
                req.getRequestURI()));
    }

    /**
     * 405 — la ruta existe pero no acepta ese verbo.
     *
     * <p>Es la respuesta correcta a intentar {@code DELETE /api/pedidos/3}: un
     * pedido confirmado es un comprobante y no se borra
     * (CONTEXTO_NEGOCIO.md §6). El 405 dice justamente eso, que la operacion no
     * esta permitida sobre ese recurso, y la cabecera {@code Allow} informa
     * cuales si lo estan.</p>
     *
     * <p>Sin este handler, la excepcion caia en el catch-all y salia como 500:
     * un error del servidor cuando en realidad el servidor esta funcionando
     * bien y quien se equivoco fue el cliente.</p>
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> metodoNoSoportado(HttpRequestMethodNotSupportedException ex,
                                                           HttpServletRequest req) {
        String permitidos = ex.getSupportedHttpMethods() == null ? ""
                : ex.getSupportedHttpMethods().toString();
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(
                ErrorResponse.de(405, "Method Not Allowed",
                        "El metodo " + ex.getMethod() + " no esta permitido para este recurso"
                                + (permitidos.isEmpty() ? "" : ". Permitidos: " + permitidos),
                        req.getRequestURI()));
    }

    /** 415 — el cuerpo llego con un Content-Type que la API no acepta. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> tipoDeContenidoNoSoportado(
            HttpMediaTypeNotSupportedException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(
                ErrorResponse.de(415, "Unsupported Media Type",
                        "El tipo de contenido " + ex.getContentType()
                                + " no esta soportado. Usar application/json",
                        req.getRequestURI()));
    }

    /** 404 — la ruta no corresponde a ningun endpoint. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> rutaInexistente(NoResourceFoundException ex,
                                                         HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ErrorResponse.de(404, "Not Found",
                        "No existe el endpoint " + req.getRequestURI(), req.getRequestURI()));
    }

    /**
     * 409 — una restriccion de la base rechazo la operacion.
     *
     * <p>Es la red de contencion: los Services validan antes para dar mensajes
     * claros, pero si algo se escapa —una clave foranea, un UNIQUE— esto evita
     * que salga un 500 con el texto del driver de MySQL.</p>
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integridadDeDatos(DataIntegrityViolationException ex,
                                                           HttpServletRequest req) {
        log.warn("Violacion de integridad en {}: {}", req.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErrorResponse.de(409, "Conflict",
                "La operacion viola una restriccion de integridad de la base de datos",
                req.getRequestURI()));
    }

    /**
     * 500 — cualquier otra cosa.
     *
     * <p>Se registra el stack trace completo en el log del servidor, pero al
     * cliente se le devuelve un mensaje generico: los detalles internos no
     * salen por la API.</p>
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> errorInesperado(Exception ex, HttpServletRequest req) {
        log.error("Error no controlado en {}", req.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ErrorResponse.de(500, "Internal Server Error",
                        "Ocurrio un error inesperado en el servidor", req.getRequestURI()));
    }
}
