package com.tpo.almacen.controller;

import com.tpo.almacen.dto.MovimientoStockDTO;
import com.tpo.almacen.security.ContextoAutenticacion;
import com.tpo.almacen.service.MovimientoStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Consulta de la auditoria de stock.
 *
 * <p>Solo lectura. Los movimientos no se crean ni se editan por API: los genera
 * el sistema cuando ocurre un hecho que mueve stock. Un endpoint para crearlos a
 * mano permitiria escribir una historia que no paso.</p>
 *
 * <p>Permisos (Etapa 2): es informacion interna del almacen, no del cliente
 * — los dos metodos exigen rol Administrador.</p>
 */
@RestController
@RequestMapping("/api/movimientos")
@Tag(name = "Movimientos de stock", description = "Auditoria de entradas y salidas")
public class MovimientoStockController {

    private final MovimientoStockService movimientoStockService;

    public MovimientoStockController(MovimientoStockService movimientoStockService) {
        this.movimientoStockService = movimientoStockService;
    }

    /** @param tipo filtro opcional: "entrada" o "salida". */
    @GetMapping
    @Operation(summary = "Lista los movimientos de stock, del mas reciente al mas viejo (Administrador)")
    public List<MovimientoStockDTO> listar(@RequestParam(required = false) String tipo) {
        ContextoAutenticacion.exigirAdministrador();
        return tipo == null
                ? movimientoStockService.listar()
                : movimientoStockService.listarPorTipo(tipo);
    }

    @GetMapping("/producto/{idProducto}")
    @Operation(summary = "Historial de movimientos de un producto (Administrador)")
    public List<MovimientoStockDTO> porProducto(@PathVariable Integer idProducto) {
        ContextoAutenticacion.exigirAdministrador();
        return movimientoStockService.listarPorProducto(idProducto);
    }
}
