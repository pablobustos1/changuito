package com.tpo.almacen.controller;

import com.tpo.almacen.dto.CarritoDTO;
import com.tpo.almacen.dto.request.ActualizarCantidadRequest;
import com.tpo.almacen.dto.request.AgregarAlCarritoRequest;
import com.tpo.almacen.security.ContextoAutenticacion;
import com.tpo.almacen.service.CarritoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints del carrito de compras.
 *
 * <p><b>Sobre el {@code idUsuario} en la ruta (Etapa 2):</b> ya hay JWT (ver
 * {@code com.tpo.almacen.security}), pero las rutas conservan el
 * {@code idUsuario} para no romper la coleccion de Postman ni los tests de
 * integracion existentes. Lo que cambio es que ese id ya no alcanza por si
 * solo: {@link ContextoAutenticacion#exigirPropioOAdministrador} verifica, al
 * principio de cada metodo, que coincide con el id del token o que quien pide
 * es Administrador. Antes cualquiera que supiera o adivinara un id operaba
 * sobre ese carrito; ahora el id de la URL es una eleccion de recurso, no una
 * prueba de identidad.</p>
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
    @Operation(summary = "Ve el carrito de un usuario, con su total (el propio o un Administrador)")
    public CarritoDTO ver(@PathVariable Integer idUsuario) {
        ContextoAutenticacion.exigirPropioOAdministrador(idUsuario);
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
    @Operation(summary = "Agrega un producto al carrito (el propio usuario o un Administrador)")
    public CarritoDTO agregar(@PathVariable Integer idUsuario,
                              @Valid @RequestBody AgregarAlCarritoRequest datos) {
        ContextoAutenticacion.exigirPropioOAdministrador(idUsuario);
        return carritoService.agregarProducto(idUsuario, datos);
    }

    /** Fija la cantidad de una linea. Reemplaza, no suma. */
    @PutMapping("/{idUsuario}/items/{idProducto}")
    @Operation(summary = "Cambia la cantidad de un producto del carrito (el propio usuario o un Administrador)")
    public CarritoDTO actualizarCantidad(@PathVariable Integer idUsuario,
                                         @PathVariable Integer idProducto,
                                         @Valid @RequestBody ActualizarCantidadRequest datos) {
        ContextoAutenticacion.exigirPropioOAdministrador(idUsuario);
        return carritoService.actualizarCantidad(idUsuario, idProducto, datos);
    }

    @DeleteMapping("/{idUsuario}/items/{idProducto}")
    @Operation(summary = "Saca un producto del carrito (el propio usuario o un Administrador)")
    public CarritoDTO quitar(@PathVariable Integer idUsuario,
                             @PathVariable Integer idProducto) {
        ContextoAutenticacion.exigirPropioOAdministrador(idUsuario);
        return carritoService.quitarProducto(idUsuario, idProducto);
    }

    /** Vacia el carrito. La entidad se conserva para la proxima compra. */
    @DeleteMapping("/{idUsuario}")
    @Operation(summary = "Vacia el carrito (el propio usuario o un Administrador)")
    public ResponseEntity<Void> vaciar(@PathVariable Integer idUsuario) {
        ContextoAutenticacion.exigirPropioOAdministrador(idUsuario);
        carritoService.vaciar(idUsuario);
        return ResponseEntity.noContent().build();
    }
}
