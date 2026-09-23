package com.tpo.almacen.controller;

import com.tpo.almacen.dto.PedidoDTO;
import com.tpo.almacen.dto.request.ConfirmarPedidoRequest;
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
    @Operation(summary = "Confirma el carrito y genera el pedido")
    public ResponseEntity<PedidoDTO> confirmar(@PathVariable Integer idUsuario,
                                               @Valid @RequestBody ConfirmarPedidoRequest datos) {
        PedidoDTO pedido = pedidoService.confirmar(idUsuario, datos);
        return ResponseEntity
                .created(URI.create("/api/pedidos/" + pedido.idPedido()))
                .body(pedido);
    }

    @GetMapping("/usuario/{idUsuario}")
    @Operation(summary = "Historial de compras de un usuario")
    public List<PedidoDTO> historial(@PathVariable Integer idUsuario) {
        return pedidoService.historial(idUsuario);
    }

    @GetMapping
    @Operation(summary = "Lista todos los pedidos")
    public List<PedidoDTO> listarTodos() {
        return pedidoService.listarTodos();
    }

    @GetMapping("/{idPedido}")
    @Operation(summary = "Obtiene un pedido por id")
    public PedidoDTO obtener(@PathVariable Integer idPedido) {
        return pedidoService.obtener(idPedido);
    }
}
