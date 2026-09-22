package com.tpo.almacen.repository;

import com.tpo.almacen.model.ProductoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de {@link ProductoProveedor}.
 *
 * <p>La gestion de que proveedor abastece que producto quedo fuera del alcance
 * de esta entrega. La interfaz existe porque DISENO.md §5.1 define un
 * repository por entidad y porque la Etapa 2 la va a usar.</p>
 */
@Repository
public interface ProductoProveedorRepository extends JpaRepository<ProductoProveedor, Integer> {

    List<ProductoProveedor> findByProducto_IdProducto(Integer idProducto);

    List<ProductoProveedor> findByProveedor_IdProveedor(Integer idProveedor);
}
