package com.tpo.almacen.repository;

import com.tpo.almacen.model.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Acceso a datos de {@link MovimientoStock}. */
@Repository
public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Integer> {

    /** Auditoria completa, del movimiento mas reciente al mas viejo. */
    List<MovimientoStock> findAllByOrderByFechaDesc();

    /** Historial de un producto: como llego a su stock actual. */
    List<MovimientoStock> findByProducto_IdProductoOrderByFechaDesc(Integer idProducto);

    /** Filtrado por "entrada" o "salida". */
    List<MovimientoStock> findByTipoIgnoreCaseOrderByFechaDesc(String tipo);
}
