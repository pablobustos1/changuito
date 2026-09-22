package com.tpo.almacen.repository;

import com.tpo.almacen.model.MedioPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Acceso a datos de {@link MedioPago}. */
@Repository
public interface MedioPagoRepository extends JpaRepository<MedioPago, Integer> {

    /**
     * Busca un medio de pago por tipo.
     *
     * <p>En esta entrega no hay seleccion de medio de pago: el pedido se
     * confirma con el medio predeterminado, "Transferencia", que se busca con
     * este metodo. La columna {@code PEDIDO.idMedioPago} es NOT NULL, asi que
     * siempre tiene que haber uno.</p>
     */
    Optional<MedioPago> findByTipoIgnoreCase(String tipo);
}
