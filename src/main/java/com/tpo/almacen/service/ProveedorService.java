package com.tpo.almacen.service;

import com.tpo.almacen.dto.request.ProveedorRequest;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.model.Proveedor;
import com.tpo.almacen.repository.ProveedorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logica de negocio de los proveedores.
 *
 * <p>Cubre los casos de uso del administrador: observar, agregar y sacar
 * proveedores.</p>
 *
 * <h2>La baja es logica</h2>
 * <p>Sacar un proveedor apaga su bandera {@code activo}; la fila no se borra.
 * Un proveedor puede tener ordenes de compra historicas que lo referencian, y
 * borrarlo fisicamente las dejaria apuntando a nada — o directamente lo
 * impediria la clave foranea. Dar de baja conserva el historial y deja abierta
 * la posibilidad de reactivarlo.</p>
 */
@Service
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }

    /**
     * Lista proveedores.
     *
     * @param incluirInactivos {@code true} devuelve tambien los dados de baja.
     *        El listado habitual muestra solo los activos; el administrador
     *        necesita ver los inactivos para poder reactivarlos.
     */
    @Transactional(readOnly = true)
    public List<Proveedor> listar(boolean incluirInactivos) {
        return incluirInactivos
                ? proveedorRepository.findAllByOrderByNombreAsc()
                : proveedorRepository.findByActivoTrueOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Proveedor obtener(Integer id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor", id));
    }

    @Transactional(readOnly = true)
    public List<Proveedor> buscarPorNombre(String nombre) {
        return proveedorRepository.findByNombreContainingIgnoreCaseAndActivoTrue(nombre);
    }

    /**
     * Da de alta un proveedor.
     *
     * <p>Si ya existe uno con ese nombre pero esta dado de baja, no se crea una
     * segunda fila: el mensaje indica que corresponde reactivarlo. Crear un
     * duplicado dejaria dos proveedores con el mismo nombre y el historial
     * partido entre los dos.</p>
     */
    @Transactional
    public Proveedor crear(ProveedorRequest datos) {
        proveedorRepository.findByNombreIgnoreCase(datos.nombre()).ifPresent(existente -> {
            String estado = Boolean.TRUE.equals(existente.getActivo())
                    ? "Ya existe un proveedor con ese nombre"
                    : "Existe un proveedor con ese nombre dado de baja (id "
                      + existente.getIdProveedor() + "). Reactivalo en lugar de crear uno nuevo";
            throw new ReglaNegocioException(estado);
        });

        return proveedorRepository.save(
                new Proveedor(datos.nombre(), datos.direccion(), datos.telefono()));
    }

    @Transactional
    public Proveedor actualizar(Integer id, ProveedorRequest datos) {
        Proveedor proveedor = obtener(id);

        proveedorRepository.findByNombreIgnoreCase(datos.nombre()).ifPresent(otro -> {
            if (!otro.getIdProveedor().equals(id)) {
                throw new ReglaNegocioException(
                        "Ya existe otro proveedor con el nombre '" + datos.nombre() + "'");
            }
        });

        proveedor.setNombre(datos.nombre());
        proveedor.setDireccion(datos.direccion());
        proveedor.setTelefono(datos.telefono());
        return proveedorRepository.save(proveedor);
    }

    /**
     * Baja logica.
     *
     * <p>Dar de baja algo que ya esta dado de baja se rechaza en vez de no
     * hacer nada: en una operacion de administracion, un mensaje explicito
     * evita creer que se actuo sobre el proveedor equivocado.</p>
     */
    @Transactional
    public void darDeBaja(Integer id) {
        Proveedor proveedor = obtener(id);
        if (!Boolean.TRUE.equals(proveedor.getActivo())) {
            throw new ReglaNegocioException(
                    "El proveedor '" + proveedor.getNombre() + "' ya esta dado de baja");
        }
        proveedor.setActivo(false);
        proveedorRepository.save(proveedor);
    }

    /** Vuelve a habilitar un proveedor dado de baja. */
    @Transactional
    public Proveedor activar(Integer id) {
        Proveedor proveedor = obtener(id);
        if (Boolean.TRUE.equals(proveedor.getActivo())) {
            throw new ReglaNegocioException(
                    "El proveedor '" + proveedor.getNombre() + "' ya esta activo");
        }
        proveedor.setActivo(true);
        return proveedorRepository.save(proveedor);
    }
}
