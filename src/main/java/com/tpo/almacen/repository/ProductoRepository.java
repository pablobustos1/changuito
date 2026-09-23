package com.tpo.almacen.repository;

import com.tpo.almacen.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Acceso a datos de {@link Producto}. */
@Repository
public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    /**
     * Catalogo que ve el cliente: solo productos habilitados
     * (CONTEXTO_NEGOCIO.md §3.2).
     *
     * <p>Un producto queda fuera por dos caminos: la baja logica del
     * administrador o el stock en cero. Los dos apagan {@code disponible}, asi
     * que este unico filtro cubre ambos.</p>
     */
    List<Producto> findByDisponibleTrue();

    /** Catalogo filtrado por categoria, tambien solo habilitados. */
    List<Producto> findByDisponibleTrueAndCategoria_IdCategoria(Integer idCategoria);

    /**
     * Listado completo para el administrador, incluidos los dados de baja.
     * A diferencia del cliente, el admin necesita ver lo que no esta a la venta
     * para poder reactivarlo.
     */
    List<Producto> findAllByOrderByNombreAsc();

    /** Busqueda parcial por nombre. */
    List<Producto> findByNombreContainingIgnoreCase(String nombre);

    /**
     * Productos con stock igual o menor a un umbral. Sostiene la vista de stock
     * del administrador: con umbral 0 devuelve los agotados.
     */
    List<Producto> findByStockActualLessThanEqualOrderByStockActualAsc(Integer umbral);

    /** Todos los productos, del que menos stock tiene al que mas. */
    List<Producto> findAllByOrderByStockActualAsc();

    /** Todos los productos, del que mas stock tiene al que menos. */
    List<Producto> findAllByOrderByStockActualDesc();

    /**
     * Productos por debajo de un umbral, sin incluirlo.
     *
     * <p>Sostiene el panel de alertas: "menos de 5 unidades" es
     * {@code LessThan(5)}, no {@code LessThanEqual(5)}.</p>
     */
    List<Producto> findByStockActualLessThanOrderByStockActualAsc(Integer umbral);

    /**
     * Si alguna categoria tiene productos asignados.
     *
     * <p>Lo consulta CategoriaService antes de borrar: la clave foranea
     * impediria el DELETE de todos modos, pero preguntando antes se responde un
     * mensaje claro en vez de dejar que explote la restriccion de la base.</p>
     */
    boolean existsByCategoria_IdCategoria(Integer idCategoria);
}
