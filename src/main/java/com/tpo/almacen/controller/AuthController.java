package com.tpo.almacen.controller;

import com.tpo.almacen.dto.SesionDTO;
import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.LoginRequest;
import com.tpo.almacen.dto.request.RestablecerContrasenaRequest;
import com.tpo.almacen.dto.request.SolicitarResetRequest;
import com.tpo.almacen.security.ContextoAutenticacion;
import com.tpo.almacen.service.RestablecerContrasenaService;
import com.tpo.almacen.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Inicio de sesion y restablecimiento de la sesion al recargar la pagina.
 *
 * <p>Etapa 2: el login valida credenciales y ademas emite un token (JWT, ver
 * {@code com.tpo.almacen.security}). El cliente lo guarda y lo manda en el
 * header {@code Authorization: Bearer <token>} de cada pedido privado — ya
 * no alcanza con mandar el id "a mano", el servidor valida la identidad por
 * el token.</p>
 *
 * <p>No hay logout en el servidor: el token no tiene estado que revocar, asi
 * que "cerrar sesion" es simplemente que el cliente deje de mandarlo (lo
 * borra de donde lo tenga guardado).</p>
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
    private final RestablecerContrasenaService restablecerContrasenaService;

    public AuthController(UsuarioService usuarioService,
                          RestablecerContrasenaService restablecerContrasenaService) {
        this.usuarioService = usuarioService;
        this.restablecerContrasenaService = restablecerContrasenaService;
    }

    /**
     * POST y no GET aunque solo consulte: las credenciales viajan en el cuerpo,
     * no en la URL. Con GET terminarian en el historial del navegador y en los
     * logs de acceso del servidor.
     */
    @PostMapping("/login")
    @Operation(summary = "Valida credenciales y devuelve el usuario junto con el token de sesion")
    public SesionDTO login(@Valid @RequestBody LoginRequest credenciales) {
        return usuarioService.autenticar(credenciales);
    }

    /**
     * Restablece la sesion al recargar la pagina: el cliente ya tiene el
     * token guardado (no la contrasena, nunca) y lo manda para confirmar que
     * sigue siendo valido y para traer los datos de usuario actualizados en
     * vez de reusar una copia vieja del navegador.
     */
    @GetMapping("/sesion")
    @Operation(summary = "Valida el token actual y devuelve los datos del usuario")
    public UsuarioDTO sesion() {
        ContextoAutenticacion.exigirAutenticado();
        return usuarioService.obtener(ContextoAutenticacion.idUsuarioActual());
    }

    /**
     * Pide el link de recuperacion de contrasena. Siempre devuelve 204, exista
     * o no ese email: la respuesta no puede delatar que emails estan
     * registrados (ver {@code RestablecerContrasenaService#solicitar}).
     */
    @PostMapping("/olvide-contrasena")
    @Operation(summary = "Envia por mail un link para restablecer la contrasena")
    public ResponseEntity<Void> olvideContrasena(@Valid @RequestBody SolicitarResetRequest datos) {
        restablecerContrasenaService.solicitar(datos.email());
        return ResponseEntity.noContent().build();
    }

    /** Consume el token del link y fija la contrasena nueva. */
    @PostMapping("/restablecer-contrasena")
    @Operation(summary = "Restablece la contrasena a partir del token del mail")
    public ResponseEntity<Void> restablecerContrasena(@Valid @RequestBody RestablecerContrasenaRequest datos) {
        restablecerContrasenaService.restablecer(datos.token(), datos.contrasenaNueva());
        return ResponseEntity.noContent().build();
    }
}
