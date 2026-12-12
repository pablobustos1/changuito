package com.tpo.almacen.controller;

import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.ActualizarPerfilRequest;
import com.tpo.almacen.dto.request.CambiarContrasenaRequest;
import com.tpo.almacen.dto.request.UsuarioRegistroRequest;
import com.tpo.almacen.security.ContextoAutenticacion;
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
 *
 * <p>Permisos (Etapa 2): {@code registrar} sigue publico. {@code listar} es
 * solo Administrador — es un dato de todas las cuentas, no de la propia.
 * {@code obtener} y {@code actualizarPerfil} son del propio usuario o un
 * Administrador.</p>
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
    @Operation(summary = "Lista los usuarios registrados (Administrador)")
    public List<UsuarioDTO> listar() {
        ContextoAutenticacion.exigirAdministrador();
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un usuario por id (el propio usuario o un Administrador)")
    public UsuarioDTO obtener(@PathVariable Integer id) {
        ContextoAutenticacion.exigirPropioOAdministrador(id);
        return usuarioService.obtener(id);
    }

    /** Edita nombre, apellido y telefono. Email y rol no se tocan por aca. */
    @PutMapping("/{id}")
    @Operation(summary = "Actualiza el perfil (el propio usuario o un Administrador)")
    public UsuarioDTO actualizarPerfil(@PathVariable Integer id,
                                       @Valid @RequestBody ActualizarPerfilRequest datos) {
        ContextoAutenticacion.exigirPropioOAdministrador(id);
        return usuarioService.actualizarPerfil(id, datos);
    }

    /** Cambio de contrasena estando logueado: exige la contrasena actual. */
    @PutMapping("/{id}/contrasena")
    @Operation(summary = "Cambia la contrasena (el propio usuario o un Administrador)")
    public ResponseEntity<Void> cambiarContrasena(@PathVariable Integer id,
                                                  @Valid @RequestBody CambiarContrasenaRequest datos) {
        ContextoAutenticacion.exigirPropioOAdministrador(id);
        usuarioService.cambiarContrasena(id, datos);
        return ResponseEntity.noContent().build();
    }
}
