package com.tpo.almacen.controller;

import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.UsuarioRegistroRequest;
import com.tpo.almacen.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * Endpoints de usuarios.
 *
 * <p>Ningun metodo devuelve la entidad {@code Usuario}: siempre
 * {@link UsuarioDTO}, que no tiene campo para la contrasena.</p>
 */
@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Registro y consulta de usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /** Registro publico. Siempre crea un Cliente (CONTEXTO_NEGOCIO.md §2). */
    @PostMapping
    @Operation(summary = "Registra un usuario nuevo con rol Cliente")
    public ResponseEntity<UsuarioDTO> registrar(@Valid @RequestBody UsuarioRegistroRequest datos) {
        UsuarioDTO creado = usuarioService.registrar(datos);
        return ResponseEntity
                .created(URI.create("/api/usuarios/" + creado.idUsuario()))
                .body(creado);
    }

    @GetMapping
    @Operation(summary = "Lista los usuarios registrados")
    public List<UsuarioDTO> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un usuario por id")
    public UsuarioDTO obtener(@PathVariable Integer id) {
        return usuarioService.obtener(id);
    }
}
