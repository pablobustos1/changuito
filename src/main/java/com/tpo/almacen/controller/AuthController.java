package com.tpo.almacen.controller;

import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.LoginRequest;
import com.tpo.almacen.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * Inicio de sesion.
 *
 * <p>El login es simple: valida las credenciales y devuelve el usuario. No
 * emite token ni crea sesion — el cliente se queda con el id y lo usa para
 * operar sobre su carrito. Manejo de sesiones y autorizacion por rol quedan
 * para la Etapa 2.</p>
 *
 * <p>Va en su propio controller y no dentro de {@code UsuarioController}
 * porque autenticar no es una operacion sobre el recurso "usuario": no lo crea,
 * no lo consulta ni lo modifica. Mezclarlas haria que {@code /usuarios}
 * signifique dos cosas distintas.</p>
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacion", description = "Inicio de sesion")
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /**
     * POST y no GET aunque solo consulte: las credenciales viajan en el cuerpo,
     * no en la URL. Con GET terminarian en el historial del navegador y en los
     * logs de acceso del servidor.
     */
    @PostMapping("/login")
    @Operation(summary = "Valida credenciales y devuelve el usuario")
    public UsuarioDTO login(@Valid @RequestBody LoginRequest credenciales) {
        return usuarioService.autenticar(credenciales);
    }
}
