package com.tpo.almacen.repository;

import com.tpo.almacen.model.PedidoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de {@link PedidoProveedor}.
 *
 * <p>El ciclo de reposicion con proveedores quedo fuera del alcance de esta
 * entrega. La interfaz existe por la misma razon que
 * {@link ProductoProveedorRepository}.</p>
 */
@Repository
public interface PedidoProveedorRepository extends JpaRepository<PedidoProveedor, Integer> {

    List<PedidoProveedor> findByProveedor_IdProveedorOrderByFechaDesc(Integer idProveedor);

    List<PedidoProveedor> findByEstadoIgnoreCaseOrderByFechaDesc(String estado);
}
