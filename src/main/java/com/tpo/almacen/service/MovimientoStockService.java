package com.tpo.almacen.service;

import com.tpo.almacen.dto.MovimientoStockDTO;
import com.tpo.almacen.model.MovimientoStock;
import com.tpo.almacen.model.Producto;
import com.tpo.almacen.repository.MovimientoStockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Auditoria de entradas y salidas de stock.
 *
 * <p>Sin estos registros el stock seria un numero sin historia: se podria ver
 * cuanto hay, pero no como se llego a ese valor. Es lo que le permite al
 * administrador reconstruir que paso con un producto
 * (CONTEXTO_NEGOCIO.md §4).</p>
 */
@Service
public class MovimientoStockService {

    /** Salida de mercaderia: una venta confirmada. */
    public static final String TIPO_SALIDA = "salida";

    /** Entrada de mercaderia: recepcion de un pedido a proveedor. */
    public static final String TIPO_ENTRADA = "entrada";

    private final MovimientoStockRepository movimientoStockRepository;

    public MovimientoStockService(MovimientoStockRepository movimientoStockRepository) {
        this.movimientoStockRepository = movimientoStockRepository;
    }

    /**
     * Registra una salida de stock.
     *
     * <p>La cantidad se guarda siempre positiva: el sentido del movimiento lo da
     * {@code tipo}, no el signo. Guardar negativos obligaria a recordar el
     * criterio cada vez que se suma una columna.</p>
     */
    @Transactional
    public void registrarSalida(Producto producto, int cantidad, String detalle) {
        movimientoStockRepository.save(
                new MovimientoStock(producto, TIPO_SALIDA, cantidad, detalle));
    }

    /** Registra una entrada. Lo usara la recepcion de proveedores en la Etapa 2. */
    @Transactional
    public void registrarEntrada(Producto producto, int cantidad, String detalle) {
        movimientoStockRepository.save(
                new MovimientoStock(producto, TIPO_ENTRADA, cantidad, detalle));
    }

    @Transactional(readOnly = true)
    public List<MovimientoStockDTO> listar() {
        return aDTO(movimientoStockRepository.findAllByOrderByFechaDesc());
    }

    @Transactional(readOnly = true)
    public List<MovimientoStockDTO> listarPorProducto(Integer idProducto) {
        return aDTO(movimientoStockRepository.findByProducto_IdProductoOrderByFechaDesc(idProducto));
    }

    @Transactional(readOnly = true)
    public List<MovimientoStockDTO> listarPorTipo(String tipo) {
        return aDTO(movimientoStockRepository.findByTipoIgnoreCaseOrderByFechaDesc(tipo));
    }

    private List<MovimientoStockDTO> aDTO(List<MovimientoStock> movimientos) {
        return movimientos.stream().map(MovimientoStockDTO::desdeEntidad).toList();
    }
}
