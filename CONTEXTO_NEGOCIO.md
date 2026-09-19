# Contexto de Negocio — Sistema de E-commerce para Almacén

> Este documento explica el "por qué" detrás de las reglas del sistema. Leer junto
> con `DISEÑO.md` (que define el "qué" — entidades, relaciones, patrones). Cuando
> una regla de negocio no esté clara al implementar un endpoint o un método de
> Service, la respuesta debería salir de este documento antes de asumir algo.

## 1. Qué resuelve la aplicación

Un almacén de barrio, que tradicionalmente vende solo de forma presencial, ofrece
venta online con carrito de compras. El sistema resuelve dos problemas conectados:

1. **Para el cliente:** comprar productos de forma simple, con carrito, distintos
   medios de pago, e historial para repetir compras habituales sin rearmar todo.
2. **Para el almacén:** que el control de stock no dependa de que alguien lo revise
   a mano. El sistema conecta automáticamente la venta al cliente con la reposición
   del proveedor — cuando un producto se agota, el sistema lo detecta solo y ese es
   el disparador para reponerlo.

## 2. Roles del sistema

Hay dos tipos de usuario (entidad `Rol`), con permisos y flujos distintos:

- **Cliente:** navega el catálogo, compra, gestiona su carrito, consulta su historial.
- **Administrador:** gestiona el catálogo, proveedores, y el ciclo de reposición de
  stock. No compra — opera el negocio.

El registro público (`POST /usuarios`) siempre asigna rol Cliente por defecto. No
existe un endpoint público para auto-asignarse rol Administrador — los admins se
gestionan de otra forma (carga directa en base, o un endpoint protegido aparte,
fuera del alcance de esta etapa si no da el tiempo).

## 3. Flujo del Cliente

1. Se registra o inicia sesión.
2. Ve el catálogo de productos habilitados, puede filtrar por categoría.
3. Selecciona un producto e indica cantidad → se agrega a su `Carrito` **sin
   descontar stock todavía**. El carrito no reserva stock.
4. Desde el carrito puede editar cantidades o eliminar productos.
5. Confirma el carrito → el sistema valida stock disponible de cada producto en
   ese momento (no antes).
   - Si hay stock suficiente: continúa a elegir medio de pago y dirección de envío.
   - Si no hay stock suficiente: se informa el faltante, el usuario ajusta cantidades.
6. Confirma el pago:
   - **Pago exitoso:** se genera el `Pedido` (vía `PedidoFactory`, a partir del
     carrito) con estado `"confirmado"`. Esto dispara `EventoPedidoConfirmado`, que
     hace reaccionar a los observadores (ver sección 5). El carrito se vacía.
   - **Pago fallido:** el `Pedido` no se genera (o queda en estado `"cancelado"`,
     a definir en implementación), y el carrito se mantiene intacto con sus productos.
7. Consulta su historial de `Pedido` (no de `Carrito` — el carrito es transitorio
   y se reutiliza; el historial de compras reales vive en `Pedido`). Puede usar un
   pedido anterior como base para repetir la compra sin rearmar todo desde cero.

### Por qué el carrito no reserva stock
Si el carrito reservara stock al agregar un producto, dos clientes navegando el
mismo producto sin intención real de comprar bloquearían stock innecesariamente.
La validación real ocurre recién al confirmar, que es el momento en que la compra
es intencional.

## 4. Flujo del Administrador

1. Gestiona productos, categorías y proveedores (alta, baja, modificación).
2. Da de alta relaciones `ProductoProveedor` (qué proveedor abastece qué producto
   y a qué precio de compra).
3. Cuando el stock de un producto está bajo (o llegó a cero, ver evento de stock
   agotado), genera un `PedidoProveedor` — una orden de compra a un proveedor,
   con su `DetallePedidoProveedor` (qué productos y en qué cantidad se piden).
4. Cuando la mercadería llega físicamente, marca el `PedidoProveedor` como
   `"recibido"` (Update de estado). Esto dispara `EventoPedidoProveedorRecibido`.
5. Puede consultar el historial de `MovimientoStock` (auditoría de toda entrada y
   salida de stock) y el historial de pedidos de clientes.

## 5. El ciclo de eventos (Observer) — regla de negocio central

Este es el corazón del sistema, más allá de un e-commerce genérico. Tres eventos
de negocio, cada uno con sus reacciones encadenadas:

### Evento 1: `EventoPedidoConfirmado`
Se dispara cuando `PedidoService` confirma un pedido (paso 6 del flujo Cliente).
Reacciones (en `ObservadorDescuentoStock` y `ObservadorNotificacionCompra`):
- Se descuenta `stockActual` de cada producto del pedido.
- Se genera un `MovimientoStock` de tipo `"salida"` por cada línea.
- Se envía notificación/comprobante al usuario.
- Si al descontar, el stock de algún producto llega a 0, se publica el
  **Evento 2** desde dentro de esta misma reacción.

### Evento 2: `EventoStockAgotado`
Se dispara cuando un producto llega a `stockActual == 0`.
Reacción (en `ObservadorAlertaStockMinimo`):
- El producto se marca como no disponible (para que no se pueda seguir
  comprando mientras no haya stock).
- Se notifica al administrador (a nivel de esta etapa, puede ser tan simple como
  un log o un registro consultable — no hace falta un sistema de notificaciones
  push real).

### Evento 3: `EventoPedidoProveedorRecibido`
Se dispara cuando el Administrador marca un `PedidoProveedor` como `"recibido"`
(paso 4 del flujo Administrador).
Reacción (en `ObservadorRecepcionProveedor`):
- Se aumenta `stockActual` de cada producto según `DetallePedidoProveedor`.
- Se genera un `MovimientoStock` de tipo `"entrada"` por cada línea.
- El producto vuelve a estar disponible si estaba marcado como agotado.

### El caso de uso integrador (para tener presente al codear y al defender)
Un cliente compra el último producto disponible → se confirma el pedido → se
descuenta stock → llega a cero → se dispara alerta de faltante → el administrador
genera una orden de compra → llega la mercadería → se marca como recibida → se
repone el stock automáticamente. Ninguna clase le pregunta directamente a otra si
pasó algo — están desacopladas gracias a `GestorEventos`.

## 6. Reglas de negocio puntuales a validar en el código

- **Stock nunca negativo:** al confirmar un pedido, validar que
  `cantidad solicitada <= stockActual` para cada producto, antes de descontar.
- **Precio congelado en el pedido:** `DetallePedido.precioUnitario` se copia del
  precio del producto al momento de confirmar — si después cambia el precio del
  producto, los pedidos ya confirmados no se ven afectados.
- **Un pedido confirmado no se edita ni se borra:** solo cambia su `estado`.
- **El carrito es del usuario, uno activo a la vez:** al confirmarse el pedido,
  el carrito se vacía (no se borra la entidad, se limpian sus `DetalleCarrito`)
  para que el usuario pueda seguir usándolo en compras futuras.
