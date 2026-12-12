package com.tpo.almacen.controller;

import com.tpo.almacen.dto.request.CategoriaRequest;
import com.tpo.almacen.model.Categoria;
import com.tpo.almacen.security.ContextoAutenticacion;
import com.tpo.almacen.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * Endpoints de categorias.
 *
 * <p>Devuelve la entidad directamente y no un DTO: {@code DISENO.md} §5.2 no
 * define un CategoriaDTO, y la entidad no tiene relaciones LAZY que resolver ni
 * campos que ocultar. Agregar un DTO aca seria una capa sin proposito.</p>
 *
 * <p>Permisos (Etapa 2): {@code listar} y {@code obtener} son publicos (el
 * catalogo se filtra por categoria sin sesion). {@code crear},
 * {@code actualizar} y {@code eliminar} exigen rol Administrador.</p>
 */
@RestController
@RequestMapping("/api/categorias")
@Tag(name = "Categorias", description = "Categorias del catalogo")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    @Operation(summary = "Lista todas las categorias")
    public List<Categoria> listar() {
        return categoriaService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene una categoria por id")
    public Categoria obtener(@PathVariable Integer id) {
        return categoriaService.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Crea una categoria (Administrador)")
    public ResponseEntity<Categoria> crear(@Valid @RequestBody CategoriaRequest datos) {
        ContextoAutenticacion.exigirAdministrador();
        Categoria creada = categoriaService.crear(datos);
        // 201 con Location: el cliente recibe la URL del recurso nuevo.
        return ResponseEntity
                .created(URI.create("/api/categorias/" + creada.getIdCategoria()))
                .body(creada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifica una categoria existente (Administrador)")
    public Categoria actualizar(@PathVariable Integer id,
                                @Valid @RequestBody CategoriaRequest datos) {
        ContextoAutenticacion.exigirAdministrador();
        return categoriaService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Elimina una categoria, si no tiene productos asignados (Administrador)")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        ContextoAutenticacion.exigirAdministrador();
        categoriaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
