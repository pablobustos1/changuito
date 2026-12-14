package com.tpo.almacen.controller;

import com.tpo.almacen.dto.PedidoDTO;
import com.tpo.almacen.dto.request.ConfirmarPedidoRequest;
import com.tpo.almacen.security.ContextoAutenticacion;
import com.tpo.almacen.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * Endpoints de pedidos.
 *
 * <p>No hay POST para crear un pedido a mano: el unico camino es confirmar un
 * carrito (DISENO.md §4). Tampoco hay PUT ni DELETE — un pedido confirmado es un
 * comprobante y no se edita ni se borra (CONTEXTO_NEGOCIO.md §6). Las
 * operaciones que faltan faltan a proposito.</p>
 *
 * <p>Permisos (Etapa 2): {@code confirmar} es solo del propio usuario — un
 * Administrador no compra en nombre de otro (mismo {@code idUsuario} en la
 * URL que valida {@code CarritoController}). {@code historial} si admite
 * Administrador, para que pueda revisar el historial de cualquier cuenta.
 * {@code listarTodos} es solo Administrador — es el historial de ventas de
 * todas las cuentas, lo que necesita la pantalla de administracion.
 * {@code obtener} no tiene {@code idUsuario} en la URL, asi que la
 * verificacion de dueno la hace {@link PedidoService#obtener}, despues de
 * cargar el pedido y saber de quien es.</p>
 */
@RestController
@RequestMapping("/api/pedidos")
@Tag(name = "Pedidos", description = "Confirmacion de compras e historial")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    /**
     * Confirma el carrito del usuario y genera el comprobante.
     *
     * <p>Devuelve 201: a diferencia de las operaciones del carrito, aca si nace
     * un recurso nuevo con URL propia, y por eso lleva cabecera
     * {@code Location}.</p>
     */
    @PostMapping("/usuario/{idUsuario}")
    @Operation(summary = "Confirma el carrito y genera el pedido (solo el propio usuario, un Administrador no puede comprar en su nombre)")
    public ResponseEntity<PedidoDTO> confirmar(@PathVariable Integer idUsuario,
                                               @Valid @RequestBody ConfirmarPedidoRequest datos) {
        ContextoAutenticacion.exigirPropio(idUsuario);
        PedidoDTO pedido = pedidoService.confirmar(idUsuario, datos);
        return ResponseEntity
                .created(URI.create("/api/pedidos/" + pedido.idPedido()))
                .body(pedido);
    }

    @GetMapping("/usuario/{idUsuario}")
    @Operation(summary = "Historial de compras de un usuario (el propio usuario o un Administrador)")
    public List<PedidoDTO> historial(@PathVariable Integer idUsuario) {
        ContextoAutenticacion.exigirPropioOAdministrador(idUsuario);
        return pedidoService.historial(idUsuario);
    }

    @GetMapping
    @Operation(summary = "Lista todos los pedidos (Administrador)")
    public List<PedidoDTO> listarTodos() {
        ContextoAutenticacion.exigirAdministrador();
        return pedidoService.listarTodos();
    }

    @GetMapping("/{idPedido}")
    @Operation(summary = "Obtiene un pedido por id (el dueno del pedido o un Administrador)")
    public PedidoDTO obtener(@PathVariable Integer idPedido) {
        return pedidoService.obtener(idPedido);
    }
}
