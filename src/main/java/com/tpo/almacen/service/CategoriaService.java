package com.tpo.almacen.service;

import com.tpo.almacen.dto.request.CategoriaRequest;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.model.Categoria;
import com.tpo.almacen.repository.CategoriaRepository;
import com.tpo.almacen.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logica de negocio de las categorias del catalogo.
 *
 * <p>Las categorias existen para que el cliente pueda filtrar el catalogo
 * (CONTEXTO_NEGOCIO.md §3.2) y son requisito para dar de alta un producto: todo
 * producto pertenece a una.</p>
 */
@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    /**
     * Inyeccion por constructor, no por campo con {@code @Autowired}.
     *
     * <p>Deja las dependencias en {@code final} —no pueden cambiar despues de
     * construido el objeto—, hace imposible instanciar el Service sin ellas, y
     * permite crearlo en un test pasandole dobles de prueba sin necesidad de
     * Spring.</p>
     */
    public CategoriaService(CategoriaRepository categoriaRepository,
                            ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categoriaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Categoria obtener(Integer id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoria", id));
    }

    @Transactional
    public Categoria crear(CategoriaRequest datos) {
        validarNombreLibre(datos.nombre(), null);
        return categoriaRepository.save(new Categoria(datos.nombre(), datos.detalle()));
    }

    @Transactional
    public Categoria actualizar(Integer id, CategoriaRequest datos) {
        Categoria categoria = obtener(id);
        validarNombreLibre(datos.nombre(), id);
        categoria.setNombre(datos.nombre());
        categoria.setDetalle(datos.detalle());
        return categoriaRepository.save(categoria);
    }

    /**
     * Borrado fisico, permitido solo si ningun producto la usa.
     *
     * <p>La clave foranea de PRODUCTO impediria el DELETE igual, pero
     * preguntando antes se responde un mensaje que explica el problema en vez
     * de dejar que suba el error del driver.</p>
     */
    @Transactional
    public void eliminar(Integer id) {
        Categoria categoria = obtener(id);
        if (productoRepository.existsByCategoria_IdCategoria(id)) {
            throw new ReglaNegocioException(
                    "No se puede eliminar la categoria '" + categoria.getNombre()
                            + "' porque tiene productos asignados. Reasignalos primero.");
        }
        categoriaRepository.delete(categoria);
    }

    /**
     * Impide dos categorias con el mismo nombre.
     *
     * @param idQueSeEdita id de la categoria que se esta modificando, o
     *        {@code null} si es un alta. Sirve para que renombrar una categoria
     *        dejandole su propio nombre no se detecte como duplicado.
     */
    private void validarNombreLibre(String nombre, Integer idQueSeEdita) {
        categoriaRepository.findByNombreIgnoreCase(nombre).ifPresent(existente -> {
            if (!existente.getIdCategoria().equals(idQueSeEdita)) {
                throw new ReglaNegocioException(
                        "Ya existe una categoria con el nombre '" + nombre + "'");
            }
        });
    }
}
