package com.tpo.almacen.dto;

import com.tpo.almacen.dto.request.AgregarAlCarritoRequest;
import com.tpo.almacen.dto.request.UsuarioRegistroRequest;
import com.tpo.almacen.model.*;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifica la conversion de entidad a DTO y las validaciones de entrada.
 *
 * <p>No levanta el contexto de Spring ni toca la base: arma los objetos en
 * memoria. Lo que se prueba es la logica de mapeo, que no necesita ninguna de
 * las dos cosas.</p>
 */
class DtoTest {

    private static Validator validator;

    @BeforeAll
    static void init() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    private Producto unProducto(String nombre, String precio, int stock) {
        Categoria categoria = new Categoria("Almacen", "Productos de almacen");
        categoria.setIdCategoria(1);
        Producto producto = new Producto(nombre, "detalle", new BigDecimal(precio), stock, categoria);
        producto.setIdProducto(10);
        return producto;
    }

    private Usuario unUsuario() {
        Rol rol = new Rol("Cliente");
        rol.setIdRol(1);
        Usuario usuario = new Usuario("Ana", "Perez", "ana@mail.com", "1155550000",
                "$2a$10$hashDeEjemploQueNuncaDebeSalirPorLaApi", rol);
        usuario.setIdUsuario(7);
        return usuario;
    }

    @Test
    @DisplayName("UsuarioDTO no expone la contrasena y aplana el rol")
    void usuarioDtoOcultaLaContrasena() {
        Usuario usuario = unUsuario();

        UsuarioDTO dto = UsuarioDTO.desdeEntidad(usuario);

        assertEquals(7, dto.idUsuario());
        assertEquals("ana@mail.com", dto.email());
        assertEquals("Cliente", dto.rol());
        // El hash existe en la entidad pero no tiene donde aparecer en el DTO.
        assertFalse(dto.toString().contains("hashDeEjemplo"),
                "El DTO no debe exponer la contrasena por ningun camino");
    }

    @Test
    @DisplayName("ProductoDTO aplana la categoria en id y nombre")
    void productoDtoAplanaLaCategoria() {
        ProductoDTO dto = ProductoDTO.desdeEntidad(unProducto("Yerba", "3500.00", 12));

        assertEquals("Yerba", dto.nombre());
        assertEquals(0, new BigDecimal("3500.00").compareTo(dto.precio()));
        assertEquals(12, dto.stockActual());
        assertTrue(dto.disponible());
        assertEquals(1, dto.idCategoria());
        assertEquals("Almacen", dto.nombreCategoria());
    }

    @Test
    @DisplayName("CarritoDTO suma los items y arma las lineas con el precio vigente")
    void carritoDtoSumaItems() {
        Carrito carrito = new Carrito(unUsuario());
        carrito.setIdCarrito(3);

        Producto yerba = unProducto("Yerba", "3500.00", 12);
        carrito.agregarDetalle(new DetalleCarrito(yerba, 2, new BigDecimal("7000.00")));

        Producto azucar = unProducto("Azucar", "1200.00", 5);
        carrito.agregarDetalle(new DetalleCarrito(azucar, 3, new BigDecimal("3600.00")));

        carrito.setSumaTotal(new BigDecimal("10600.00"));

        CarritoDTO dto = CarritoDTO.desdeEntidad(carrito);

        assertEquals(2, dto.detalles().size());
        assertEquals(5, dto.cantidadItems(), "2 + 3 unidades");
        assertEquals(0, new BigDecimal("10600.00").compareTo(dto.sumaTotal()));
        // El carrito muestra el precio vigente, no uno congelado.
        assertEquals(0, new BigDecimal("3500.00").compareTo(dto.detalles().get(0).precioActual()));
        assertEquals(12, dto.detalles().get(0).stockDisponible());
    }

    @Test
    @DisplayName("DetallePedidoDTO respeta el precio congelado, no el actual del producto")
    void detallePedidoUsaElPrecioCongelado() {
        // El producto hoy vale 5000, pero se compro cuando valia 3500.
        Producto producto = unProducto("Yerba", "5000.00", 12);
        DetallePedido linea = new DetallePedido(
                producto, 2, new BigDecimal("3500.00"), new BigDecimal("7000.00"));

        DetallePedidoDTO dto = DetallePedidoDTO.desdeEntidad(linea);

        assertEquals(0, new BigDecimal("3500.00").compareTo(dto.precioUnitario()),
                "El comprobante debe mostrar lo que se pago, no el precio actual");
        assertEquals(0, new BigDecimal("7000.00").compareTo(dto.subTotal()));
    }

    @Test
    @DisplayName("PedidoDTO compone sus lineas y el medio de pago")
    void pedidoDtoComponeLineas() {
        MedioPago transferencia = new MedioPago("Transferencia", "Predeterminado");
        transferencia.setIdMedioPago(1);

        Pedido pedido = new Pedido(unUsuario(), "pagado", "Av. Siempreviva 742", transferencia);
        pedido.setIdPedido(55);
        pedido.agregarDetalle(new DetallePedido(
                unProducto("Yerba", "3500.00", 12), 2,
                new BigDecimal("3500.00"), new BigDecimal("7000.00")));
        pedido.setTotal(new BigDecimal("7000.00"));

        PedidoDTO dto = PedidoDTO.desdeEntidad(pedido);

        assertEquals(55, dto.idPedido());
        assertEquals("pagado", dto.estado());
        assertEquals("Transferencia", dto.medioPago());
        assertEquals("Ana Perez", dto.nombreUsuario());
        assertEquals(1, dto.detalles().size());
        assertNotNull(dto.fecha());
    }

    @Test
    @DisplayName("Bean Validation rechaza una cantidad menor a 1")
    void validacionRechazaCantidadCero() {
        var invalido = new AgregarAlCarritoRequest(10, 0);
        assertEquals(1, validator.validate(invalido).size());

        var valido = new AgregarAlCarritoRequest(10, 1);
        assertTrue(validator.validate(valido).isEmpty());
    }

    @Test
    @DisplayName("Bean Validation rechaza email sin arroba, telefono corto y contrasena corta")
    void validacionRechazaRegistroInvalido() {
        var invalido = new UsuarioRegistroRequest("Ana", "Perez", "no-es-un-email", "115555", "123");

        var camposConError = validator.validate(invalido).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());

        assertEquals(java.util.Set.of("email", "telefono", "contrasena"), camposConError);

        var valido = new UsuarioRegistroRequest("Ana", "Perez", "ana@mail.com", "1155550000", "secreto123");
        assertTrue(validator.validate(valido).isEmpty());
    }

    @Test
    @DisplayName("El telefono exige exactamente 10 digitos, sin letras ni simbolos")
    void validacionDelTelefono() {
        java.util.function.Function<String, Boolean> aceptado = telefono ->
                validator.validate(new UsuarioRegistroRequest(
                        "Ana", "Perez", "ana@mail.com", telefono, "secreto123")).isEmpty();

        assertTrue(aceptado.apply("1155550000"), "10 digitos: valido");

        assertFalse(aceptado.apply("115555000"), "9 digitos: corto");
        assertFalse(aceptado.apply("11555500001"), "11 digitos: largo");
        assertFalse(aceptado.apply("11-5555-0000"), "con guiones");
        assertFalse(aceptado.apply("11 5555 0000"), "con espacios");
        assertFalse(aceptado.apply("+541155550000"), "con prefijo internacional");
        assertFalse(aceptado.apply("11555500aa"), "con letras");
    }

    @Test
    @DisplayName("El email tiene que tener arroba")
    void validacionDelEmail() {
        java.util.function.Function<String, Boolean> aceptado = email ->
                validator.validate(new UsuarioRegistroRequest(
                        "Ana", "Perez", email, "1155550000", "secreto123")).isEmpty();

        assertTrue(aceptado.apply("ana@mail.com"));
        assertTrue(aceptado.apply("ana.perez@sub.dominio.com.ar"));

        assertFalse(aceptado.apply("ana.mail.com"), "sin arroba");
        assertFalse(aceptado.apply("ana@"), "sin dominio");
        assertFalse(aceptado.apply("@mail.com"), "sin nombre");
        assertFalse(aceptado.apply("hola"), "texto suelto");
    }
}
