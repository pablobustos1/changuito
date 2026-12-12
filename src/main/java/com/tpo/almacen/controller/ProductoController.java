package com.tpo.almacen.controller;

import com.tpo.almacen.dto.ProductoDTO;
import com.tpo.almacen.dto.request.ProductoRequest;
import com.tpo.almacen.security.ContextoAutenticacion;
import com.tpo.almacen.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * Endpoints de productos: catalogo para el cliente, ABM y stock para el
 * administrador.
 *
 * <p>Permisos (Etapa 2): {@code catalogo}, {@code buscar} y {@code obtener}
 * son publicos (es lo que ve cualquiera sin iniciar sesion, incluido el
 * catalogo de la tienda). {@code listarTodos}, {@code stock}, {@code crear},
 * {@code actualizar}, {@code darDeBaja} y {@code activar} son operaciones de
 * administracion y exigen rol Administrador.</p>
 */
@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Catalogo, alta/baja/modificacion y stock")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    /**
     * Catalogo del cliente: solo productos disponibles.
     *
     * @param idCategoria filtro opcional. Estando o no, la respuesta nunca
     *        incluye productos dados de baja ni agotados.
     */
    @GetMapping
    @Operation(summary = "Catalogo de productos disponibles, opcionalmente por categoria")
    public List<ProductoDTO> catalogo(@RequestParam(required = false) Integer idCategoria) {
        return idCategoria == null
                ? productoService.listarCatalogo()
                : productoService.listarCatalogoPorCategoria(idCategoria);
    }

    /**
     * Vista del administrador. Es una ruta aparte y no un parametro del
     * catalogo: son dos vistas con proposito distinto, y el cliente no deberia
     * poder pedir la del administrador cambiando un query param.
     */
    @GetMapping("/todos")
    @Operation(summary = "Todos los productos, incluidos los dados de baja (Administrador)")
    public List<ProductoDTO> listarTodos() {
        ContextoAutenticacion.exigirAdministrador();
        return productoService.listarTodos();
    }

    @GetMapping("/buscar")
    @Operation(summary = "Busca productos por nombre parcial")
    public List<ProductoDTO> buscar(@RequestParam String nombre) {
        return productoService.buscarPorNombre(nombre);
    }

    /**
     * @param umbral stock maximo a listar. Por defecto 5, que muestra los que
     *        estan por agotarse. Con 0 quedan solo los agotados.
     */
    @GetMapping("/stock")
    @Operation(summary = "Productos con stock igual o menor al umbral (Administrador)")
    public List<ProductoDTO> stock(@RequestParam(defaultValue = "5") Integer umbral) {
        ContextoAutenticacion.exigirAdministrador();
        return productoService.listarPorStock(umbral);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un producto por id")
    public ProductoDTO obtener(@PathVariable Integer id) {
        return productoService.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Da de alta un producto con su stock inicial (Administrador)")
    public ResponseEntity<ProductoDTO> crear(@Valid @RequestBody ProductoRequest datos) {
        ContextoAutenticacion.exigirAdministrador();
        ProductoDTO creado = productoService.crear(datos);
        return ResponseEntity
                .created(URI.create("/api/productos/" + creado.idProducto()))
                .body(creado);
    }

    /**
     * Modifica un producto. El campo {@code stockActual} del cuerpo se ignora:
     * el stock solo cambia por eventos de negocio (DISENO.md §4).
     */
    @PutMapping("/{id}")
    @Operation(summary = "Modifica un producto (el stock enviado se ignora) (Administrador)")
    public ProductoDTO actualizar(@PathVariable Integer id,
                                  @Valid @RequestBody ProductoRequest datos) {
        ContextoAutenticacion.exigirAdministrador();
        return productoService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Da de baja un producto (baja logica) (Administrador)")
    public ResponseEntity<Void> darDeBaja(@PathVariable Integer id) {
        ContextoAutenticacion.exigirAdministrador();
        productoService.darDeBaja(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/activar")
    @Operation(summary = "Vuelve a publicar un producto dado de baja, si tiene stock (Administrador)")
    public ProductoDTO activar(@PathVariable Integer id) {
        ContextoAutenticacion.exigirAdministrador();
        return productoService.activar(id);
    }
}
