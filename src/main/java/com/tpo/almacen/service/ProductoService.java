package com.tpo.almacen.service;

import com.tpo.almacen.dto.ProductoDTO;
import com.tpo.almacen.dto.request.ProductoRequest;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.exception.StockInsuficienteException;
import com.tpo.almacen.model.Categoria;
import com.tpo.almacen.model.Producto;
import com.tpo.almacen.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logica de negocio de los productos: catalogo, ABM y stock.
 *
 * <p>Concentra tres reglas de DISENO.md §4 que no pueden vivir en otro lado:</p>
 * <ol>
 *   <li>El stock no se edita a mano por endpoint.</li>
 *   <li>La baja es logica, no borrado fisico.</li>
 *   <li>Un producto sin stock deja de estar disponible.</li>
 * </ol>
 */
@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaService categoriaService;

    /**
     * Depende de CategoriaService y no de CategoriaRepository directamente: al
     * crear un producto hace falta resolver su categoria, y la regla "si no
     * existe, 404" ya esta escrita ahi. Duplicarla seria arriesgarse a que las
     * dos versiones se separen.
     */
    public ProductoService(ProductoRepository productoRepository,
                           CategoriaService categoriaService) {
        this.productoRepository = productoRepository;
        this.categoriaService = categoriaService;
    }

    // ------------------------------------------------------------- CONSULTAS

    /** Catalogo del cliente: solo lo que se puede comprar. */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarCatalogo() {
        return aDTO(productoRepository.findByDisponibleTrue());
    }

    /** Catalogo filtrado por categoria. Valida que la categoria exista. */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarCatalogoPorCategoria(Integer idCategoria) {
        categoriaService.obtener(idCategoria);
        return aDTO(productoRepository.findByDisponibleTrueAndCategoria_IdCategoria(idCategoria));
    }

    /**
     * Listado del administrador: incluye los dados de baja y los agotados.
     *
     * <p>Es un endpoint distinto y no un parametro del catalogo porque son dos
     * vistas con proposito distinto. El cliente nunca deberia poder pedir "y
     * mostrame tambien los que no se venden".</p>
     */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarTodos() {
        return aDTO(productoRepository.findAllByOrderByNombreAsc());
    }

    @Transactional(readOnly = true)
    public List<ProductoDTO> buscarPorNombre(String nombre) {
        return aDTO(productoRepository.findByNombreContainingIgnoreCase(nombre));
    }

    /**
     * Vista de stock del administrador.
     *
     * @param umbral devuelve los productos con stock igual o menor a este
     *        valor, ordenados de menor a mayor. Con 0 quedan solo los agotados.
     */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarPorStock(Integer umbral) {
        return aDTO(productoRepository.findByStockActualLessThanEqualOrderByStockActualAsc(umbral));
    }

    /**
     * Umbral a partir del cual un producto se considera en alerta.
     *
     * <p>Menos de cinco unidades: queda poco margen antes de tener que
     * reponer.</p>
     */
    public static final int UMBRAL_ALERTA = 5;

    /**
     * Todos los productos ordenados por stock.
     *
     * @param ascendente {@code true} deja arriba los que estan por agotarse,
     *        que es lo que se quiere mirar primero
     */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarOrdenadosPorStock(boolean ascendente) {
        return aDTO(ascendente
                ? productoRepository.findAllByOrderByStockActualAsc()
                : productoRepository.findAllByOrderByStockActualDesc());
    }

    /**
     * Productos que necesitan atencion: menos de {@link #UMBRAL_ALERTA} unidades.
     *
     * <p>Incluye los agotados, que son el caso extremo del mismo problema.</p>
     */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarAlertasDeStock() {
        return aDTO(productoRepository
                .findByStockActualLessThanOrderByStockActualAsc(UMBRAL_ALERTA));
    }

    @Transactional(readOnly = true)
    public ProductoDTO obtener(Integer id) {
        return ProductoDTO.desdeEntidad(buscarEntidad(id));
    }

    /** Devuelve la entidad. Para uso de otros Services, no de los Controllers. */
    @Transactional(readOnly = true)
    public Producto buscarEntidad(Integer id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }

    // ------------------------------------------------------------------- ABM

    /** Alta. Es el unico momento en que el stock se fija desde afuera. */
    @Transactional
    public ProductoDTO crear(ProductoRequest datos) {
        Categoria categoria = categoriaService.obtener(datos.idCategoria());

        Producto producto = new Producto(
                datos.nombre(), datos.detalle(), datos.precio(),
                datos.stockActual(), categoria);
        producto.setImagen(datos.imagen());

        // Un producto que nace sin stock no deberia aparecer en el catalogo.
        producto.setDisponible(datos.stockActual() > 0);

        return ProductoDTO.desdeEntidad(productoRepository.save(producto));
    }

    /**
     * Modificacion.
     *
     * <p><b>{@code stockActual} se ignora deliberadamente.</b> Viene en el
     * request porque el mismo record sirve para el alta, pero aca se descarta:
     * DISENO.md §4 establece que el stock solo cambia por eventos de negocio.
     * Si se pudiera editar a mano, el numero y los MovimientoStock contarian
     * historias distintas y la auditoria dejaria de servir.</p>
     */
    @Transactional
    public ProductoDTO actualizar(Integer id, ProductoRequest datos) {
        Producto producto = buscarEntidad(id);
        if (!Boolean.TRUE.equals(producto.getDisponible())) {
            throw new ReglaNegocioException(
                    "El producto '" + producto.getNombre()
                            + "' esta desactivado: activalo antes de modificarlo");
        }
        Categoria categoria = categoriaService.obtener(datos.idCategoria());

        producto.setNombre(datos.nombre());
        producto.setDetalle(datos.detalle());
        producto.setPrecio(datos.precio());
        producto.setCategoria(categoria);
        producto.setImagen(datos.imagen());
        // producto.setStockActual(...) -- a proposito, no.

        return ProductoDTO.desdeEntidad(productoRepository.save(producto));
    }

    /**
     * Baja logica.
     *
     * <p>No se borra la fila. Los DetallePedido de comprobantes ya emitidos
     * apuntan a este producto: borrarlo los dejaria huerfanos, y un comprobante
     * tiene que poder reimprimirse anos despues.</p>
     */
    @Transactional
    public void darDeBaja(Integer id) {
        Producto producto = buscarEntidad(id);
        if (!Boolean.TRUE.equals(producto.getDisponible())) {
            throw new ReglaNegocioException(
                    "El producto '" + producto.getNombre() + "' ya no esta disponible");
        }
        producto.setDisponible(false);
        productoRepository.save(producto);
    }

    /**
     * Vuelve a publicar un producto dado de baja.
     *
     * <p>Se rechaza si no tiene stock: publicarlo con cero unidades lo dejaria
     * visible en el catalogo para fallar reci&eacute;n al confirmar la compra.
     * Cuando entre mercaderia, vuelve solo.</p>
     */
    @Transactional
    public ProductoDTO activar(Integer id) {
        Producto producto = buscarEntidad(id);
        if (Boolean.TRUE.equals(producto.getDisponible())) {
            throw new ReglaNegocioException(
                    "El producto '" + producto.getNombre() + "' ya esta disponible");
        }
        if (producto.getStockActual() == null || producto.getStockActual() <= 0) {
            throw new ReglaNegocioException(
                    "No se puede publicar '" + producto.getNombre()
                            + "' porque no tiene stock. Se habilitara al reponerlo.");
        }
        producto.setDisponible(true);
        return ProductoDTO.desdeEntidad(productoRepository.save(producto));
    }

    // ----------------------------------------------------------------- STOCK

    /**
     * Descuenta unidades del stock de un producto.
     *
     * <p>Lo invoca PedidoService al confirmar una compra. La regla vive aca y no
     * alla para que ningun otro Service escriba directamente sobre el stock: si
     * la resta estuviera repartida, la condicion "al llegar a cero, se despublica"
     * habria que recordar aplicarla en cada lugar.</p>
     *
     * <p>Implementa dos reglas de CONTEXTO_NEGOCIO.md:</p>
     * <ul>
     *   <li>§6 — el stock nunca queda negativo: se valida antes de restar.</li>
     *   <li>§5, Evento 2 — al llegar a cero el producto se marca como no
     *       disponible, para que no se pueda seguir comprando.</li>
     * </ul>
     *
     * @throws StockInsuficienteException si se piden mas unidades de las que hay
     */
    @Transactional
    public void descontarStock(Producto producto, int cantidad) {
        int disponible = producto.getStockActual() != null ? producto.getStockActual() : 0;

        if (cantidad > disponible) {
            throw new StockInsuficienteException(producto.getNombre(), cantidad, disponible);
        }

        int restante = disponible - cantidad;
        producto.setStockActual(restante);

        if (restante == 0) {
            producto.setDisponible(false);
        }

        productoRepository.save(producto);
    }

    private List<ProductoDTO> aDTO(List<Producto> productos) {
        return productos.stream().map(ProductoDTO::desdeEntidad).toList();
    }
}
