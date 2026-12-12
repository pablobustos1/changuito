package com.tpo.almacen.controller;

import com.tpo.almacen.dto.request.ProveedorRequest;
import com.tpo.almacen.model.Proveedor;
import com.tpo.almacen.security.ContextoAutenticacion;
import com.tpo.almacen.service.ProveedorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * Endpoints de proveedores. Casos de uso del administrador.
 *
 * <p>Permisos (Etapa 2): a diferencia de productos/categorias, aca no hay
 * vista publica — ni el listado es del cliente — asi que los seis metodos
 * exigen rol Administrador.</p>
 */
@RestController
@RequestMapping("/api/proveedores")
@Tag(name = "Proveedores", description = "Gestion de proveedores del almacen")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    /**
     * @param incluirInactivos parametro opcional. Por defecto el listado
     *        muestra solo los activos; con {@code true} aparecen tambien los
     *        dados de baja, que es lo que el administrador necesita para
     *        reactivar alguno.
     */
    @GetMapping
    @Operation(summary = "Lista proveedores activos, o todos si se pide (Administrador)")
    public List<Proveedor> listar(
            @RequestParam(defaultValue = "false") boolean incluirInactivos) {
        ContextoAutenticacion.exigirAdministrador();
        return proveedorService.listar(incluirInactivos);
    }

    @GetMapping("/buscar")
    @Operation(summary = "Busca proveedores activos por nombre parcial (Administrador)")
    public List<Proveedor> buscar(@RequestParam String nombre) {
        ContextoAutenticacion.exigirAdministrador();
        return proveedorService.buscarPorNombre(nombre);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un proveedor por id (Administrador)")
    public Proveedor obtener(@PathVariable Integer id) {
        ContextoAutenticacion.exigirAdministrador();
        return proveedorService.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Da de alta un proveedor (Administrador)")
    public ResponseEntity<Proveedor> crear(@Valid @RequestBody ProveedorRequest datos) {
        ContextoAutenticacion.exigirAdministrador();
        Proveedor creado = proveedorService.crear(datos);
        return ResponseEntity
                .created(URI.create("/api/proveedores/" + creado.getIdProveedor()))
                .body(creado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifica un proveedor existente (Administrador)")
    public Proveedor actualizar(@PathVariable Integer id,
                                @Valid @RequestBody ProveedorRequest datos) {
        ContextoAutenticacion.exigirAdministrador();
        return proveedorService.actualizar(id, datos);
    }

    /**
     * Baja logica. Devuelve 204 igual que un borrado fisico: desde afuera el
     * recurso dejo de estar en el listado, y como se implementa por dentro no
     * es asunto del cliente.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Da de baja un proveedor (baja logica) (Administrador)")
    public ResponseEntity<Void> darDeBaja(@PathVariable Integer id) {
        ContextoAutenticacion.exigirAdministrador();
        proveedorService.darDeBaja(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH y no PUT: modifica un solo aspecto del recurso, no lo reemplaza.
     */
    @PatchMapping("/{id}/activar")
    @Operation(summary = "Reactiva un proveedor dado de baja (Administrador)")
    public Proveedor activar(@PathVariable Integer id) {
        ContextoAutenticacion.exigirAdministrador();
        return proveedorService.activar(id);
    }
}
