package com.tpo.almacen.controller;

import com.tpo.almacen.dto.CarritoDTO;
import com.tpo.almacen.dto.request.ActualizarCantidadRequest;
import com.tpo.almacen.dto.request.AgregarAlCarritoRequest;
import com.tpo.almacen.service.CarritoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints del carrito de compras.
 *
 * <p><b>Sobre el {@code idUsuario} en la ruta:</b> esta entrega no tiene sesion
 * ni token. El login devuelve el UsuarioDTO y el cliente se queda con el id,
 * que despues manda en cada llamada. Es una consecuencia directa de haber
 * dejado JWT para la Etapa 2; cuando exista sesion, el id saldra del token y
 * desaparecera de la URL.</p>
 *
 * <p>El carrito se modela como un sub-recurso del usuario y sus lineas como
 * items dentro de el: {@code /api/carrito/{idUsuario}/items/{idProducto}} se lee
 * solo. La linea se identifica por el producto y no por su
 * {@code idDetalleCarrito}, porque desde afuera lo que importa es "el arroz que
 * tengo en el carrito", no el numero interno de esa fila.</p>
 */
@RestController
@RequestMapping("/api/carrito")
@Tag(name = "Carrito", description = "Carrito de compras del cliente")
public class CarritoController {

    private final CarritoService carritoService;

    public CarritoController(CarritoService carritoService) {
        this.carritoService = carritoService;
    }

    /** Devuelve el carrito con sus lineas, la cantidad de items y el total. */
    @GetMapping("/{idUsuario}")
    @Operation(summary = "Ve el carrito de un usuario, con su total")
    public CarritoDTO ver(@PathVariable Integer idUsuario) {
        return carritoService.ver(idUsuario);
    }

    /**
     * Agrega un producto o le suma cantidad si ya estaba.
     *
     * <p>Devuelve 200 y no 201 aunque pueda crear la linea: la respuesta es el
     * carrito completo actualizado, que es lo que el cliente necesita para
     * repintar la pantalla, y no un recurso nuevo con URL propia.</p>
     */
    @PostMapping("/{idUsuario}/items")
    @Operation(summary = "Agrega un producto al carrito")
    public CarritoDTO agregar(@PathVariable Integer idUsuario,
                              @Valid @RequestBody AgregarAlCarritoRequest datos) {
        return carritoService.agregarProducto(idUsuario, datos);
    }

    /** Fija la cantidad de una linea. Reemplaza, no suma. */
    @PutMapping("/{idUsuario}/items/{idProducto}")
    @Operation(summary = "Cambia la cantidad de un producto del carrito")
    public CarritoDTO actualizarCantidad(@PathVariable Integer idUsuario,
                                         @PathVariable Integer idProducto,
                                         @Valid @RequestBody ActualizarCantidadRequest datos) {
        return carritoService.actualizarCantidad(idUsuario, idProducto, datos);
    }

    @DeleteMapping("/{idUsuario}/items/{idProducto}")
    @Operation(summary = "Saca un producto del carrito")
    public CarritoDTO quitar(@PathVariable Integer idUsuario,
                             @PathVariable Integer idProducto) {
        return carritoService.quitarProducto(idUsuario, idProducto);
    }

    /** Vacia el carrito. La entidad se conserva para la proxima compra. */
    @DeleteMapping("/{idUsuario}")
    @Operation(summary = "Vacia el carrito")
    public ResponseEntity<Void> vaciar(@PathVariable Integer idUsuario) {
        carritoService.vaciar(idUsuario);
        return ResponseEntity.noContent().build();
    }
}
