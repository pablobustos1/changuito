-- =======================================================
-- Base de datos: Almacen
-- Motor: MySQL (según material de cátedra: driver com.mysql.cj.jdbc.driver)
-- =======================================================

CREATE DATABASE IF NOT EXISTS Almacen;
USE Almacen;

-- =======================================================
-- 1. TABLAS PRINCIPALES (Sin dependencias externas)
-- =======================================================

CREATE TABLE ROL (
    idRol INT AUTO_INCREMENT PRIMARY KEY,
    tipo VARCHAR(50) NOT NULL
);

CREATE TABLE CATEGORIA (
    idCategoria INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    detalle VARCHAR(200) NOT NULL
);

CREATE TABLE PROVEEDOR (
    idProveedor INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    telefono VARCHAR(20) NOT NULL,
    -- AGREGADO respecto del script original.
    -- Justificación: la baja de proveedores se resolvió como baja lógica, no
    -- como borrado físico. Sin esta columna no habría dónde registrar que se
    -- dejó de trabajar con un proveedor sin perder su historial.
    -- Se llama "activo" y no "disponible" porque no es el mismo concepto que
    -- PRODUCTO.disponible: aquél indica si se puede comprar el producto (y lo
    -- apagan tanto la baja del admin como el stock en cero), éste indica si se
    -- sigue operando con el proveedor.
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE MEDIOPAGO (
    idMedioPago INT AUTO_INCREMENT PRIMARY KEY,
    tipo VARCHAR(50) NOT NULL,
    detalle VARCHAR(200) NOT NULL
);

-- =======================================================
-- 2. TABLAS CON DEPENDENCIAS DE PRIMER NIVEL
-- =======================================================

CREATE TABLE USUARIO (
    idUsuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    telefono VARCHAR(20) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    idRol INT NOT NULL,
    CONSTRAINT fk_usuario_rol
        FOREIGN KEY (idRol) REFERENCES ROL(idRol)
);

CREATE TABLE PRODUCTO (
    idProducto INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    detalle VARCHAR(200) NOT NULL,
    precio DECIMAL(10, 2) NOT NULL,
    stockActual INT NOT NULL DEFAULT 0,
    -- AGREGADO respecto del script original.
    -- Justificación: DISEÑO.md §4 define el Delete de Producto como baja lógica,
    -- y CONTEXTO_NEGOCIO.md §5 (Evento 2) exige marcar el producto como "no
    -- disponible" cuando stockActual llega a 0. Sin esta columna no había dónde
    -- persistir ninguno de los dos estados. Es la única modificación al esquema.
    disponible BOOLEAN NOT NULL DEFAULT TRUE,
    idCategoria INT NOT NULL,
    -- AGREGADO respecto del script original.
    -- Justificación: foto del producto para el catálogo y la administración.
    -- Guarda una ruta o URL (no la imagen en sí), NULL si el producto no
    -- tiene foto cargada: todas las pantallas que la muestran ya caen al
    -- recuadro genérico en ese caso.
    imagen VARCHAR(255) NULL,
    CONSTRAINT fk_producto_categoria
        FOREIGN KEY (idCategoria) REFERENCES CATEGORIA(idCategoria)
);

-- =======================================================
-- 3. TABLAS DE RELACIÓN N:N Y ABASTECIMIENTO
-- =======================================================

CREATE TABLE PRODUCTOXPROVEEDOR (
    idProductoProveedor INT AUTO_INCREMENT PRIMARY KEY,
    idProducto INT NOT NULL,
    idProveedor INT NOT NULL,
    precioCompra DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_pxp_producto
        FOREIGN KEY (idProducto) REFERENCES PRODUCTO(idProducto),
    CONSTRAINT fk_pxp_proveedor
        FOREIGN KEY (idProveedor) REFERENCES PROVEEDOR(idProveedor)
);

-- Orden de compra a un proveedor (cabecera).
-- Dispara EventoPedidoProveedorRecibido cuando estado pasa a "recibido".
CREATE TABLE PEDIDOPROVEEDOR (
    idPedidoProveedor INT AUTO_INCREMENT PRIMARY KEY,
    idProveedor INT NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(50) NOT NULL,
    total DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_pp_proveedor
        FOREIGN KEY (idProveedor) REFERENCES PROVEEDOR(idProveedor)
);

-- Detalle de la orden de compra a proveedor (líneas de producto/cantidad).
CREATE TABLE DETALLEPEDIDOPROVEEDOR (
    idDetallePedidoProveedor INT AUTO_INCREMENT PRIMARY KEY,
    idPedidoProveedor INT NOT NULL,
    idProducto INT NOT NULL,
    cantidad INT NOT NULL,
    precioCompra DECIMAL(10, 2) NOT NULL,
    subTotal DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_dpp_pedidoproveedor
        FOREIGN KEY (idPedidoProveedor) REFERENCES PEDIDOPROVEEDOR(idPedidoProveedor),
    CONSTRAINT fk_dpp_producto
        FOREIGN KEY (idProducto) REFERENCES PRODUCTO(idProducto)
);

-- =======================================================
-- 4. CARRITO, PEDIDO Y MOVIMIENTOS DE STOCK
-- =======================================================

CREATE TABLE CARRITO (
    idCarrito INT AUTO_INCREMENT PRIMARY KEY,
    idUsuario INT NOT NULL,
    sumaTotal DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_carrito_usuario
        FOREIGN KEY (idUsuario) REFERENCES USUARIO(idUsuario)
);

CREATE TABLE DETALLECARRITO (
    idDetalleCarrito INT AUTO_INCREMENT PRIMARY KEY,
    idCarrito INT NOT NULL,
    idProducto INT NOT NULL,
    cantidad INT NOT NULL DEFAULT 1,
    subTotal DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_dc_carrito
        FOREIGN KEY (idCarrito) REFERENCES CARRITO(idCarrito),
    CONSTRAINT fk_dc_producto
        FOREIGN KEY (idProducto) REFERENCES PRODUCTO(idProducto)
);

-- Pedido confirmado (comprobante). No se edita ni se borra una vez creado,
-- solo cambia su estado (ver CONTEXTO_NEGOCIO.md).
CREATE TABLE PEDIDO (
    idPedido INT AUTO_INCREMENT PRIMARY KEY,
    idUsuario INT NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(50) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    idMedioPago INT NOT NULL,
    total DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_pedido_usuario
        FOREIGN KEY (idUsuario) REFERENCES USUARIO(idUsuario),
    CONSTRAINT fk_pedido_mediopago
        FOREIGN KEY (idMedioPago) REFERENCES MEDIOPAGO(idMedioPago)
);

CREATE TABLE DETALLEPEDIDO (
    idDetallePedido INT AUTO_INCREMENT PRIMARY KEY,
    idPedido INT NOT NULL,
    idProducto INT NOT NULL,
    cantidad INT NOT NULL,
    precioUnitario DECIMAL(10, 2) NOT NULL,
    subTotal DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_dp_pedido
        FOREIGN KEY (idPedido) REFERENCES PEDIDO(idPedido),
    CONSTRAINT fk_dp_producto
        FOREIGN KEY (idProducto) REFERENCES PRODUCTO(idProducto)
);

-- Auditoría de toda entrada y salida de stock (venta o recepción de proveedor).
CREATE TABLE MOVIMIENTOSTOCK (
    idMovimiento INT AUTO_INCREMENT PRIMARY KEY,
    idProducto INT NOT NULL,
    detalle VARCHAR(255),
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    tipo VARCHAR(50) NOT NULL,
    cantidad INT NOT NULL,
    CONSTRAINT fk_mov_producto
        FOREIGN KEY (idProducto) REFERENCES PRODUCTO(idProducto)
);

-- AGREGADO respecto del script original (Etapa 2).
-- Justificación: recuperación de contraseña sin sesión por link enviado al
-- email. Se guarda el hash SHA-256 del token, nunca el valor en claro (igual
-- motivo que USUARIO.contrasena, con un hash más rápido porque el token no lo
-- elige una persona y ya nace con suficiente entropía).
CREATE TABLE TOKENRESETCONTRASENA (
    idToken INT AUTO_INCREMENT PRIMARY KEY,
    tokenHash VARCHAR(64) NOT NULL UNIQUE,
    idUsuario INT NOT NULL,
    creado DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expiracion DATETIME NOT NULL,
    usado BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_tokenreset_usuario
        FOREIGN KEY (idUsuario) REFERENCES USUARIO(idUsuario)
);
