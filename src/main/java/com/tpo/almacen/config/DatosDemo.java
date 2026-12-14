package com.tpo.almacen.config;

import com.tpo.almacen.model.*;
import com.tpo.almacen.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Carga un almacen de ejemplo para poder demostrar el sistema sin cargar todo a
 * mano.
 *
 * <p><b>Solo se ejecuta con el perfil {@code demo}:</b>
 * {@code ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo}. Sin el perfil
 * la base queda como este, con los datos de referencia de {@link CargaInicial} y
 * nada mas.</p>
 *
 * <p>Esta separado de CargaInicial a proposito: aquellos son datos que el
 * sistema <b>necesita</b> para funcionar —sin el rol Cliente no se puede
 * registrar a nadie—, estos son datos de ejemplo que en un sistema real no
 * irian.</p>
 *
 * <p>El catalogo no es arbitrario: incluye a proposito un producto con una sola
 * unidad, uno agotado y uno dado de baja, para poder mostrar en vivo el
 * despublicado automatico, el error de stock insuficiente y la baja logica.</p>
 */
@Component
@Profile("demo")
@Order(20) // Despues de CargaInicial, que necesita haber creado los roles.
public class DatosDemo implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);

    public static final String EMAIL_CLIENTE = "cliente@changuito.com";
    public static final String EMAIL_ADMIN = "admin@changuito.com";
    public static final String CONTRASENA_DEMO = "changuito123";

    /** src/main/resources/static/img/productos — fotos reales, de uso libre. */
    private static final String IMG_PRODUCTOS = "/img/productos/";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final ProveedorRepository proveedorRepository;
    private final PasswordEncoder passwordEncoder;

    public DatosDemo(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                     CategoriaRepository categoriaRepository,
                     ProductoRepository productoRepository,
                     ProveedorRepository proveedorRepository,
                     PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.proveedorRepository = proveedorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Idempotente: si ya se cargo, no se duplica nada.
        if (usuarioRepository.existsByEmail(EMAIL_CLIENTE)) {
            log.info("Datos de demostracion ya presentes, no se vuelven a cargar");
            return;
        }

        crearUsuarios();
        List<Categoria> categorias = crearCategorias();
        crearProductos(categorias);
        crearProveedores();

        log.info("=========================================================");
        log.info(" Datos de demostracion cargados");
        log.info("   Cliente:       {} / {}", EMAIL_CLIENTE, CONTRASENA_DEMO);
        log.info("   Administrador: {} / {}", EMAIL_ADMIN, CONTRASENA_DEMO);
        log.info("=========================================================");
    }

    private void crearUsuarios() {
        Rol cliente = rolRepository.findByTipo(CargaInicial.ROL_CLIENTE).orElseThrow();
        Rol admin = rolRepository.findByTipo(CargaInicial.ROL_ADMINISTRADOR).orElseThrow();
        String hash = passwordEncoder.encode(CONTRASENA_DEMO);

        usuarioRepository.save(new Usuario(
                "Ana", "Gomez", EMAIL_CLIENTE, "1155550001", hash, cliente));

        // El administrador se crea aca y no por el registro publico, que siempre
        // asigna rol Cliente (CONTEXTO_NEGOCIO.md §2).
        usuarioRepository.save(new Usuario(
                "Pablo", "Bustos", EMAIL_ADMIN, "1155550002", hash, admin));
    }

    private List<Categoria> crearCategorias() {
        return categoriaRepository.saveAll(List.of(
                new Categoria("Almacen", "Productos secos y no perecederos"),
                new Categoria("Bebidas", "Gaseosas, aguas y jugos"),
                new Categoria("Lacteos", "Leche, quesos y yogures"),
                new Categoria("Limpieza", "Articulos de limpieza del hogar"),
                new Categoria("Panaderia", "Pan, facturas y galletitas")));
    }

    private void crearProductos(List<Categoria> categorias) {
        Categoria almacen = categorias.get(0);
        Categoria bebidas = categorias.get(1);
        Categoria lacteos = categorias.get(2);
        Categoria limpieza = categorias.get(3);
        Categoria panaderia = categorias.get(4);

        productoRepository.saveAll(List.of(
                producto("Yerba mate 1kg", "Tradicional con palo", "4850.00", 40, almacen,
                        IMG_PRODUCTOS + "yerba-mate.jpg"),
                producto("Arroz largo fino 1kg", "Grano entero", "1980.00", 60, almacen,
                        IMG_PRODUCTOS + "arroz.jpg"),
                producto("Fideos guiseros 500g", "Codito", "1450.00", 35, almacen,
                        IMG_PRODUCTOS + "fideos-guiseros.jpg"),
                producto("Aceite de girasol 900ml", "Botella", "3200.00", 25, almacen,
                        IMG_PRODUCTOS + "aceite-girasol.jpg"),
                producto("Azucar 1kg", "Refinada", "1750.00", 50, almacen,
                        IMG_PRODUCTOS + "azucar.jpg"),

                producto("Gaseosa cola 2.25L", "Botella retornable", "3400.00", 30, bebidas),
                producto("Agua mineral 2L", "Sin gas", "1500.00", 45, bebidas),
                producto("Jugo de naranja 1L", "Exprimido", "2300.00", 20, bebidas),

                producto("Leche entera 1L", "Sachet", "1680.00", 28, lacteos),
                producto("Queso cremoso 500g", "Horma", "6900.00", 12, lacteos),
                producto("Yogur bebible 900ml", "Frutilla", "2450.00", 18, lacteos),

                producto("Detergente 750ml", "Limon concentrado", "2890.00", 22, limpieza),
                producto("Lavandina 1L", "Comun", "1320.00", 30, limpieza),
                producto("Jabon en polvo 800g", "Para ropa blanca", "5400.00", 15, limpieza),

                producto("Pan lactal 500g", "Blanco en rebanadas", "3100.00", 14, panaderia),
                producto("Galletitas dulces 300g", "Surtidas", "1890.00", 26, panaderia),

                // Casos preparados a proposito para la demostracion:
                // uno con una sola unidad, para mostrar el despublicado automatico
                // al comprarla, y otro agotado de entrada.
                producto("Dulce de leche 400g", "ULTIMA UNIDAD - para demo", "3750.00", 1, almacen,
                        IMG_PRODUCTOS + "dulce-de-leche.jpg"),
                agotado("Cafe molido 250g", "AGOTADO - para demo", "7200.00", almacen)));
    }

    private Producto producto(String nombre, String detalle, String precio,
                              int stock, Categoria categoria) {
        return new Producto(nombre, detalle, new BigDecimal(precio), stock, categoria);
    }

    private Producto producto(String nombre, String detalle, String precio,
                              int stock, Categoria categoria, String imagen) {
        Producto p = producto(nombre, detalle, precio, stock, categoria);
        p.setImagen(imagen);
        return p;
    }

    private Producto agotado(String nombre, String detalle, String precio, Categoria categoria) {
        Producto p = producto(nombre, detalle, precio, 0, categoria);
        p.setDisponible(false);
        return p;
    }

    private void crearProveedores() {
        proveedorRepository.saveAll(List.of(
                new Proveedor("Distribuidora del Sur", "Av. Rivadavia 8200, CABA", "1143210000"),
                new Proveedor("Lacteos La Serenisima", "Ruta 5 km 82, General Rodriguez", "1143220000"),
                new Proveedor("Mayorista Vital", "Av. San Martin 1450, Moron", "1143230000")));

        // Uno dado de baja, para mostrar el listado con y sin inactivos.
        Proveedor discontinuado = new Proveedor(
                "Almacenes Rio Cuarto", "Belgrano 340, Rio Cuarto", "1143240000");
        discontinuado.setActivo(false);
        proveedorRepository.save(discontinuado);
    }
}
