# Diseño Técnico — Sistema de E-commerce para Almacén

> Documento de referencia obligatorio. Antes de escribir cualquier clase, leer este
> archivo completo y respetar nombres, atributos, relaciones y patrones tal como
> están definidos acá. No renombrar entidades, no agregar atributos que no estén
> listados, no inventar relaciones nuevas sin consultarlo primero.

## 1. Contexto técnico

- **Dominio:** e-commerce transaccional para un almacén (venta de productos a
  clientes + gestión de stock y proveedores).
- **Back-end:** Java + Spring Boot.
- **Persistencia:** JPA/Hibernate sobre base de datos SQL (MySQL).
- **Comunicación:** API REST (JSON) sobre HTTP.
- **Arquitectura:** por capas — `model` (entidades) → `repository` → `service`
  (lógica de negocio) → `controller` (endpoints).

### Nota importante: DAO vs Repository

El patrón que se aplica en este proyecto se llama **Repository**, no DAO. Son dos
conceptos relacionados pero distintos:
- **DAO** es el patrón manual con JDBC puro (interfaz + implementación con
  `PreparedStatement`) usado antes de introducir un framework.
- **Repository** es cómo Spring Data JPA resuelve el mismo problema (abstraer el
  acceso a datos) pero con ORM en vez de SQL escrito a mano.

En el código, esto se traduce en interfaces que extienden `JpaRepository<Entidad, Integer>`.
No crear clases `DAOImpl` manuales con JDBC — usar el mecanismo de Spring Data.

---

## 2. Entidades del dominio

Todas las clases van anotadas con `@Entity`, con su clave primaria marcada `@Id`
y `@GeneratedValue(strategy = GenerationType.IDENTITY)`.

### Usuario
- idUsuario (PK)
- nombre
- apellido
- email
- telefono
- contraseña
- rol (FK → Rol, `@ManyToOne`)

### Rol
- idRol (PK)
- tipo

### Categoria
- idCategoria (PK)
- nombre
- detalle

### Producto
- idProducto (PK)
- nombre
- detalle
- precio
- stockActual
- categoria (FK → Categoria, `@ManyToOne`)

### Proveedor
- idProveedor (PK)
- nombre
- direccion
- telefono

### ProductoProveedor *(clase asociativa — resuelve la relación N a N entre Producto y Proveedor)*
- idProductoProveedor (PK)
- producto (FK → Producto, `@ManyToOne`)
- proveedor (FK → Proveedor, `@ManyToOne`)
- precioCompra

### Carrito
- idCarrito (PK)
- usuario (FK → Usuario, `@ManyToOne`)
- sumaTotal

### DetalleCarrito
- idDetalleCarrito (PK)
- carrito (FK → Carrito, `@ManyToOne`)
- producto (FK → Producto, `@ManyToOne`)
- cantidad
- subTotal

### MedioPago
- idMedioPago (PK)
- tipo
- detalle

### Pedido
- idPedido (PK)
- usuario (FK → Usuario, `@ManyToOne`)
- fecha
- estado
- direccion
- medioPago (FK → MedioPago, `@ManyToOne`)
- total

### DetallePedido
- idDetallePedido (PK)
- pedido (FK → Pedido, `@ManyToOne`)
- producto (FK → Producto, `@ManyToOne`)
- cantidad
- precioUnitario *(precio del producto congelado al momento de la compra — no se lee el precio actual de Producto)*
- subTotal

### PedidoProveedor
- idPedidoProveedor (PK)
- proveedor (FK → Proveedor, `@ManyToOne`)
- fecha
- estado
- total

### DetallePedidoProveedor
- idDetallePedidoProveedor (PK)
- pedidoProveedor (FK → PedidoProveedor, `@ManyToOne`)
- producto (FK → Producto, `@ManyToOne`)
- cantidad
- precioCompra
- subTotal

### MovimientoStock
- idMovimiento (PK)
- producto (FK → Producto, `@ManyToOne`)
- detalle
- fecha
- tipo *(entrada / salida)*
- cantidad

---

## 3. Relaciones (formato StarUML)

| Desde | Hacia | Tipo | Símbolo | Cardinalidad | Descripción |
|---|---|---|---|---|---|
| Usuario | Rol | DIRECTED_ASSOCIATION | Flecha en Usuario | Usuario[\*] → Rol[1] | Un usuario tiene un rol |
| Producto | Categoria | DIRECTED_ASSOCIATION | Flecha en Producto | Producto[\*] → Categoria[1] | Un producto pertenece a una categoría |
| ProductoProveedor | Producto | ASSOCIATION | Línea simple | ProductoProveedor[\*] → Producto[1] | Clase asociativa referencia al producto |
| ProductoProveedor | Proveedor | ASSOCIATION | Línea simple | ProductoProveedor[\*] → Proveedor[1] | Clase asociativa referencia al proveedor |
| Carrito | Usuario | DIRECTED_ASSOCIATION | Flecha en Carrito | Carrito[1] → Usuario[1] | Cada carrito pertenece a un usuario |
| Carrito | DetalleCarrito | COMPOSITION | Rombo negro en Carrito | Carrito[1] → DetalleCarrito[0..\*] | El detalle no existe sin el carrito |
| DetalleCarrito | Producto | ASSOCIATION | Línea simple | DetalleCarrito[\*] → Producto[1] | Cada línea referencia un producto |
| Pedido | Usuario | DIRECTED_ASSOCIATION | Flecha en Pedido | Pedido[\*] → Usuario[1] | El historial de compras se arma por esta relación |
| Pedido | MedioPago | ASSOCIATION | Línea simple | Pedido[\*] → MedioPago[1] | Un pedido usa un medio de pago |
| Pedido | DetallePedido | COMPOSITION | Rombo negro en Pedido | Pedido[1] → DetallePedido[1..\*] | El detalle no existe sin el pedido |
| DetallePedido | Producto | ASSOCIATION | Línea simple | DetallePedido[\*] → Producto[1] | Cada línea referencia un producto |
| PedidoProveedor | Proveedor | ASSOCIATION | Línea simple | PedidoProveedor[\*] → Proveedor[1] | Un pedido a proveedor se hace a un proveedor |
| PedidoProveedor | DetallePedidoProveedor | COMPOSITION | Rombo negro en PedidoProveedor | PedidoProveedor[1] → DetallePedidoProveedor[1..\*] | El detalle no existe sin el pedido a proveedor |
| DetallePedidoProveedor | Producto | ASSOCIATION | Línea simple | DetallePedidoProveedor[\*] → Producto[1] | Cada línea referencia un producto |
| MovimientoStock | Producto | ASSOCIATION | Línea simple | MovimientoStock[\*] → Producto[1] | Cada movimiento afecta a un producto |

---

## 4. Reglas de CRUD por entidad (restricciones intencionales)

No todas las entidades tienen las 4 operaciones libres. Estas restricciones son
decisiones de diseño, no faltantes:

- **Producto:** CRUD completo, pero `stockActual` nunca se edita manualmente vía
  endpoint de Update — solo cambia por eventos de negocio (venta confirmada,
  recepción de PedidoProveedor). Delete es baja lógica, no borrado físico.
- **Pedido:** Create solo ocurre vía confirmación de Carrito (no se crea a mano
  desde el Controller). Update limitado a cambio de `estado`. No existe Delete físico
  — un pedido confirmado es un comprobante, nunca se borra ni se edita su contenido.
- **DetallePedido / DetallePedidoProveedor:** no tienen endpoints propios — se
  crean y gestionan siempre a través de su entidad padre (Pedido / PedidoProveedor).
- **PedidoProveedor:** Update de `estado` a "recibido" dispara el evento Observer
  que aumenta stock — ver sección de patrones.
- **Resto de entidades** (Usuario, Categoria, Proveedor, MedioPago, Rol): CRUD
  estándar sin restricciones especiales.

---

## 5. Patrones de diseño aplicados (5)

### 1. Repository
- Interfaces `XxxRepository extends JpaRepository<Xxx, Integer>` por cada entidad.
- Justificación: separa el acceso a datos de la lógica de negocio (DIP — los
  Services dependen de la abstracción, no de una implementación SQL concreta).

### 2. DTO (Data Transfer Object)
- `ProductoDTO`, `PedidoDTO`, `DetallePedidoDTO`, `CarritoDTO`, `DetalleCarritoDTO`,
  `UsuarioDTO`.
- Justificación: evita exponer las entidades JPA directamente por la API (oculta
  `contraseña`, evita problemas de lazy-loading, desacopla el contrato de la API
  del modelo de persistencia).
- Cada uno tiene un método estático `desdeEntidad(entidad): XxxDTO`.

### 3. Strategy
- Interfaz `IEstrategiaPago` con método `procesarPago(monto: double): boolean`.
- Implementaciones: `EstrategiaPagoTarjeta`, `EstrategiaPagoEfectivo`,
  `EstrategiaPagoTransferencia`.
- Clase de contexto: `ProcesadorPago`, usada por `PedidoService` para ejecutar el
  cobro sin conocer el algoritmo concreto.
- Justificación: cada medio de pago cobra distinto; agregar uno nuevo no debe
  modificar código existente (OCP).

### 4. Factory
- `PedidoFactory.crearDesdeCarrito(carrito, direccion, medioPago): Pedido`.
- Copia cada `DetalleCarrito` a `DetallePedido`, fija `precioUnitario` con el
  precio actual del producto en ese momento, calcula el total.
- Justificación: centraliza una lógica de creación no trivial (GRASP Creator).

### 5. Observer
- `EventoNegocio` (clase abstracta) → `EventoPedidoConfirmado`,
  `EventoStockAgotado`, `EventoPedidoProveedorRecibido`.
- `IObservador` (interfaz) con método `actualizar(evento: EventoNegocio): void`.
- `GestorEventos` — Sujeto/Publisher centralizado: mantiene la lista de
  observadores y expone `suscribir()` / `publicar()`.
- Observadores concretos: `ObservadorDescuentoStock`, `ObservadorNotificacionCompra`,
  `ObservadorAlertaStockMinimo`, `ObservadorRecepcionProveedor`.
- **Importante:** las entidades (`Pedido`, `Producto`, `PedidoProveedor`) NO
  publican eventos ellas mismas — quien publica es la capa de Service, después de
  persistir el cambio. Esto evita mezclar la entidad de dominio con lógica de
  notificación (SRP).
- Justificación: desacopla completamente quién genera el evento (Services) de
  quién reacciona (observadores). Ver `CONTEXTO_NEGOCIO.md` para el flujo completo
  de cada evento.

### Nota: Service Layer no es uno de los 5 patrones elegidos
`PedidoService`, `ProductoService`, `PedidoProveedorService` existen igual —
son parte obligatoria de la arquitectura por capas que pide la cátedra — pero no
se cuentan dentro del cupo de 5 patrones de diseño "elegidos" para la evaluación.

---

## 6. Estructura de carpetas sugerida

```
src/main/java/.../
├── model/          (entidades @Entity)
├── repository/      (interfaces JpaRepository)
├── service/         (lógica de negocio, incluye Factory y Strategy)
├── controller/       (@RestController, endpoints REST)
├── dto/             (DTOs)
├── event/            (EventoNegocio y subclases, IObservador, GestorEventos, observadores concretos)
└── payment/          (IEstrategiaPago y sus implementaciones, ProcesadorPago)
```
