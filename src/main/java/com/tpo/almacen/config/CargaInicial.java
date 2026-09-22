package com.tpo.almacen.config;

import com.tpo.almacen.model.MedioPago;
import com.tpo.almacen.model.Rol;
import com.tpo.almacen.repository.MedioPagoRepository;
import com.tpo.almacen.repository.RolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Garantiza que existan los datos de referencia sin los cuales el sistema no
 * puede operar.
 *
 * <p>No son datos de demostracion —eso son las categorias y productos de
 * ejemplo, que se cargan aparte— sino filas que el codigo necesita para
 * funcionar:</p>
 * <ul>
 *   <li>Los dos roles de CONTEXTO_NEGOCIO.md §2. Sin el rol Cliente no se puede
 *       registrar a nadie, porque USUARIO.idRol es NOT NULL.</li>
 *   <li>El medio de pago predeterminado. Esta entrega no tiene seleccion de
 *       medio de pago, pero PEDIDO.idMedioPago tambien es NOT NULL.</li>
 * </ul>
 *
 * <p>Es idempotente: solo inserta lo que falta, asi que arrancar la aplicacion
 * cien veces no duplica nada. Se hace por codigo y no con INSERT en
 * {@code schema_almacen.sql} para que el script siga siendo solo estructura, y
 * porque el codigo que depende de estos valores los busca por nombre y no por
 * id: asi no importa que numero les haya tocado.</p>
 */
@Component
@Order(10) // Antes que cualquier otra carga: el resto depende de estos datos.
public class CargaInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    public static final String ROL_CLIENTE = "Cliente";
    public static final String ROL_ADMINISTRADOR = "Administrador";
    public static final String MEDIO_PAGO_PREDETERMINADO = "Transferencia";

    private final RolRepository rolRepository;
    private final MedioPagoRepository medioPagoRepository;

    public CargaInicial(RolRepository rolRepository, MedioPagoRepository medioPagoRepository) {
        this.rolRepository = rolRepository;
        this.medioPagoRepository = medioPagoRepository;
    }

    @Override
    public void run(String... args) {
        crearRolSiFalta(ROL_CLIENTE);
        crearRolSiFalta(ROL_ADMINISTRADOR);

        if (medioPagoRepository.findByTipoIgnoreCase(MEDIO_PAGO_PREDETERMINADO).isEmpty()) {
            medioPagoRepository.save(new MedioPago(MEDIO_PAGO_PREDETERMINADO,
                    "Medio de pago predeterminado de esta entrega"));
            log.info("Medio de pago '{}' creado", MEDIO_PAGO_PREDETERMINADO);
        }
    }

    private void crearRolSiFalta(String tipo) {
        if (rolRepository.findByTipo(tipo).isEmpty()) {
            rolRepository.save(new Rol(tipo));
            log.info("Rol '{}' creado", tipo);
        }
    }
}
