# Endpoints principales

Los 15 endpoints centrales de la API. Todos cuelgan de `/api` y hablan JSON.

**Base:** `http://localhost:8080`

> La lista completa de las 36 operaciones está publicada en Swagger, con el
> servidor levantado: **http://localhost:8080/docs**

---

## Autenticación y permisos (Etapa 2)

Desde la integración con el front-end real, el login emite un **token** (JWT)
y la mayoría de las operaciones lo exigen. El código vive en
`com.tpo.almacen.security` (`JwtService`, `JwtAuthFilter`,
`ContextoAutenticacion`) — es deliberadamente liviano, sin
`spring-boot-starter-security`, ver `pom.xml`.

**Cómo se manda:** en el header `Authorization` de cada pedido privado:

```
Authorization: Bearer <token>
```

El token sale de `POST /api/auth/login` (endpoint 11, más abajo) y no vence
hasta `app.jwt.expiracion-minutos` (120 por defecto). No hay logout en el
servidor: el cliente simplemente deja de mandar el token.

**Qué significa cada código de error nuevo:**

| Código | Cuándo |
|---|---|
| `401` | No se sabe quién pide esto: falta el token, o el que llegó está vencido o mal formado (o las credenciales de login son incorrectas) |
| `403` | Se sabe quién pide esto, pero no alcanza: falta el rol Administrador, o el recurso es de otra cuenta |

**Quién puede hacer qué** (el detalle de cada endpoint, más abajo, repite esto en su lugar):

| Endpoint | Permiso |
|---|---|
| Catálogo y detalle de productos, categorías, búsqueda | Público, sin token |
| Registrar un usuario, iniciar sesión | Público, sin token |
| Vista admin de productos (`/todos`, `/stock`), alta/baja/modificación de productos y categorías | Administrador |
| Proveedores (los 6 endpoints) y movimientos de stock | Administrador |
| Listar usuarios | Administrador |
| Obtener un usuario por id, actualizar perfil | El propio usuario, o un Administrador |
| Carrito (ver, agregar, modificar, quitar, vaciar) | El propio usuario (`idUsuario` de la URL), o un Administrador |
| Confirmar compra, historial de un usuario | El propio usuario (`idUsuario` de la URL), o un Administrador |
| Listar todos los pedidos (ventas) | Administrador |
| Obtener un pedido por id | El dueño del pedido, o un Administrador |

Un `idUsuario` en la URL (carrito, historial) ya **no prueba identidad por sí
solo**: el servidor lo compara contra el id que viene adentro del token. Pedir
`/api/carrito/5` con el token de otro usuario que no sea ni ese 5 ni un
Administrador da `403`, no `200` con los datos de otro.

---

## Productos

### 1. Listar el catálogo

```
GET /api/productos
GET /api/productos?idCategoria=1
```

Devuelve solo los productos **publicados**. Un producto dado de baja o agotado
no aparece. El parámetro `idCategoria` es opcional.

| Código | Cuándo |
|---|---|
| `200` | Siempre que la consulta sea válida |
| `404` | La categoría del filtro no existe |

```json
[ { "idProducto": 1, "nombre": "Yerba mate 1kg", "precio": 4850.00,
    "stockActual": 40, "disponible": true,
    "idCategoria": 1, "nombreCategoria": "Almacen" } ]
```

### 2. Obtener un producto

```
GET /api/productos/{id}
```

| Código | Cuándo |
|---|---|
| `200` | Existe |
| `400` | El id no es un número |
| `404` | No existe |

### 3. Crear un producto

```
POST /api/productos
```

**Requiere:** rol Administrador.

Es el **único momento** en que el stock se fija desde afuera.

```json
{ "nombre": "Yerba mate 1kg", "detalle": "Tradicional con palo",
  "precio": 4850.00, "stockActual": 40, "idCategoria": 1 }
```

| Código | Cuándo |
|---|---|
| `201` | Creado. Devuelve la cabecera `Location` con la URL del nuevo recurso |
| `400` | Falta un campo, el precio es cero o negativo, o el JSON está mal formado |
| `404` | La categoría indicada no existe |
| `415` | El `Content-Type` no es `application/json` |

### 4. Modificar un producto

```
PUT /api/productos/{id}
```

**Requiere:** rol Administrador.

Mismo cuerpo que el alta. **El `stockActual` que se envíe se ignora**: el stock
solo cambia por eventos de negocio (venta confirmada o reposición), nunca a mano.

| Código | Cuándo |
|---|---|
| `200` | Actualizado |
| `400` | Datos inválidos |
| `404` | El producto o la categoría no existen |

### 5. Dar de baja un producto

```
DELETE /api/productos/{id}
```

**Requiere:** rol Administrador.

**Baja lógica**: la fila se conserva y se marca como no disponible. Los
`DetallePedido` de comprobantes ya emitidos referencian al producto; borrarlo
los dejaría huérfanos.

| Código | Cuándo |
|---|---|
| `204` | Dado de baja, sin cuerpo en la respuesta |
| `404` | No existe |
| `409` | Ya estaba dado de baja |

Para ver el borrado **físico**, ver el endpoint 8.

### 6. Ver el stock

```
GET /api/productos/stock?umbral=5
```

**Requiere:** rol Administrador.

Productos con stock menor o igual al umbral, ordenados de menor a mayor. Con
`umbral=0` quedan solo los agotados. Vista del administrador.

---

## Categorías

### 7. Listar categorías

```
GET /api/categorias
```

### 8. Eliminar una categoría

```
DELETE /api/categorias/{id}
```

**Requiere:** rol Administrador. Lo mismo vale para `POST /api/categorias` y
`PUT /api/categorias/{id}`, no listados aparte — `GET` sigue público.

Acá el borrado **sí es físico**: la fila desaparece y la consulta siguiente
devuelve `404`.

| Código | Cuándo |
|---|---|
| `204` | Eliminada |
| `404` | No existe |
| `409` | Tiene productos asignados — hay que reasignarlos primero |

---

## Proveedores

### 9. Listar proveedores

```
GET /api/proveedores
GET /api/proveedores?incluirInactivos=true
```

**Requiere:** rol Administrador — a diferencia de productos y categorías,
proveedores no tiene ninguna vista pública. Vale para los 6 endpoints de
`ProveedorController` (listar, buscar, obtener, crear, actualizar, baja
lógica, reactivar), y también para los dos de `MovimientoStockController`
(auditoría de stock).

Por defecto muestra solo los activos. Con el parámetro en `true` aparecen
también los dados de baja, que es lo que el administrador necesita para
reactivar alguno.

---

## Usuarios y autenticación

### 10. Registrar un usuario

```
POST /api/usuarios
```

```json
{ "nombre": "Ana", "apellido": "Perez", "email": "ana@mail.com",
  "telefono": "1155550000", "contrasena": "secreto123" }
```

El **rol lo fija el servidor**: siempre Cliente. No viaja en el cuerpo, para que
nadie pueda darse de alta como Administrador. La contraseña se guarda hasheada
con BCrypt y **nunca** aparece en ninguna respuesta.

| Código | Cuándo |
|---|---|
| `201` | Registrado |
| `400` | Email sin arroba, teléfono que no sean 10 dígitos, contraseña de menos de 6 caracteres |
| `409` | El email ya está registrado |

### 10.1. Actualizar el perfil

```
PUT /api/usuarios/{id}
```

**Requiere:** ser ese usuario, o un Administrador.

```json
{ "nombre": "Ana", "apellido": "Perez", "telefono": "1155550000" }
```

Solo nombre, apellido y teléfono. Ni el email (es la credencial de login) ni
el rol se editan por acá — el cambio de contraseña tiene su propio mecanismo
(ver `DOCUMENTACION.md`, sección de recuperación de contraseña).

| Código | Cuándo |
|---|---|
| `200` | Actualizado |
| `400` | Datos inválidos |
| `404` | No existe |

### 10.2. Cambiar la contraseña (con sesión)

```
PUT /api/usuarios/{id}/contrasena
```

**Requiere:** ser ese usuario, o un Administrador.

```json
{ "contrasenaActual": "secreto123", "contrasenaNueva": "nuevaClave456" }
```

Exige la contraseña **actual** antes de aceptar la nueva — estar autenticado
no alcanza, porque una sesión abierta en un equipo compartido no debería
poder cambiarla sin saberla.

| Código | Cuándo |
|---|---|
| `204` | Cambiada |
| `400` | La contraseña nueva no cumple el formato (6 a 100 caracteres) |
| `401` | La contraseña actual no es correcta |
| `403` | El usuario autenticado no es el dueño de la cuenta ni Administrador |

### 11. Iniciar sesión

```
POST /api/auth/login
```

```json
{ "email": "ana@mail.com", "contrasena": "secreto123" }
```

Es POST y no GET aunque solo consulte: las credenciales van en el cuerpo. Con
GET irían en la URL y quedarían en el historial del navegador y en los logs del
servidor.

```json
{ "usuario": { "idUsuario": 1, "nombre": "Ana", "apellido": "Perez",
    "email": "ana@mail.com", "telefono": "1155550000", "rol": "Cliente" },
  "token": "eyJhbGciOiJIUzUxMiJ9...." }
```

| Código | Cuándo |
|---|---|
| `200` | Devuelve el usuario (sin la contraseña) y el token de sesión |
| `401` | Credenciales incorrectas |

El mensaje del `401` es **idéntico** para un email inexistente y para una
contraseña equivocada. Distinguirlos permitiría averiguar qué direcciones están
registradas probando emails.

### 11.1. Restablecer la sesión al recargar

```
GET /api/auth/sesion
```

**Requiere:** un token válido (cualquier rol).

El cliente manda el token que ya tenía guardado y recibe los datos del
usuario actualizados — nunca una copia vieja del navegador. Es lo que llama
el front-end al cargar la página, antes de decidir si hay alguien
"logueado" o no.

| Código | Cuándo |
|---|---|
| `200` | El token es válido; devuelve el usuario |
| `401` | No hay token, o el que llegó está vencido o mal formado |

### 11.2. Pedir la recuperación de contraseña

```
POST /api/auth/olvide-contrasena
```

**Público** (no requiere sesión).

```json
{ "email": "ana@mail.com" }
```

Genera un token de un solo uso (vence a los 30 minutos) y lo manda por mail
con un link a `{FRONTEND_URL}/restablecer-contrasena?token=...`
(`EmailService`, configurado por `spring.mail.*` — ver `README.md`). El
token se guarda hasheado (SHA-256), nunca en claro.

| Código | Cuándo |
|---|---|
| `204` | **Siempre**, exista o no ese email — no hay forma de distinguir los dos casos desde la respuesta |

Si ya se pidió un reset para ese usuario hace menos de 60 segundos, el
pedido se ignora en silencio (mismo `204`): evita que se pueda bombardear de
mails a una cuenta ajena pidiendo el reset en loop.

### 11.3. Restablecer la contraseña con el token

```
POST /api/auth/restablecer-contrasena
```

**Público** (no requiere sesión: a esto se llega sin estar logueado).

```json
{ "token": "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx", "contrasenaNueva": "nuevaClave456" }
```

| Código | Cuándo |
|---|---|
| `204` | Contraseña actualizada; el token queda marcado como usado |
| `400` | La contraseña nueva no cumple el formato |
| `409` | El token no existe, ya fue usado, o venció |

---

## Carrito

### 12. Ver el carrito

```
GET /api/carrito/{idUsuario}
```

**Requiere:** ser ese `idUsuario` (según el token) o un Administrador. Vale
igual para los otros cuatro endpoints del carrito (agregar, modificar
cantidad, quitar, vaciar).

Devuelve las líneas, la cantidad de items y el total. Un usuario que nunca
compró recibe un carrito vacío **sin que se cree ninguna fila**: una consulta no
debería tener efectos.

### 13. Agregar un producto al carrito

```
POST /api/carrito/{idUsuario}/items
```

```json
{ "idProducto": 1, "cantidad": 2 }
```

Si el producto ya estaba, **suma cantidad** en vez de duplicar la línea. El
control de stock se hace sobre la cantidad acumulada.

**Agregar no descuenta stock.** El carrito no reserva: la validación que decide
es la de la confirmación. Si reservara, dos personas mirando el mismo producto
sin intención real de comprar bloquearían mercadería.

| Código | Cuándo |
|---|---|
| `200` | Devuelve el carrito completo actualizado |
| `400` | Cantidad menor a 1 |
| `404` | El producto o el usuario no existen |
| `409` | El producto está dado de baja, o no hay stock suficiente |

El `409` por stock trae los números desglosados:

```json
{ "status": 409, "mensaje": "Stock insuficiente de 'Yerba mate 1kg'...",
  "errores": { "producto": "Yerba mate 1kg", "solicitado": "50",
               "disponible": "40", "faltante": "10" } }
```

---

## Pedidos

### 14. Confirmar la compra

```
POST /api/pedidos/usuario/{idUsuario}
```

**Requiere:** ser ese `idUsuario` (según el token) o un Administrador. El
servidor nunca confía en el `idUsuario` de la URL por sí solo para saber
quién compra — lo valida contra el token.

```json
{ "direccion": "Av. Siempreviva 742" }
```

Es la operación central del sistema. En **una sola transacción**: valida el stock
de todas las líneas, arma el pedido congelando el precio de cada producto,
descuenta el stock, registra un movimiento de auditoría por línea y vacía el
carrito. Si algo falla, no queda nada a medio hacer.

| Código | Cuándo |
|---|---|
| `201` | Pedido creado, en estado `pagado` |
| `400` | Falta la dirección |
| `404` | El usuario no tiene carrito |
| `409` | El carrito está vacío, un producto se dio de baja, o no alcanza el stock |

### 15. Historial de compras

```
GET /api/pedidos/usuario/{idUsuario}
```

**Requiere:** ser ese `idUsuario` (según el token) o un Administrador.

> Además existen `GET /api/pedidos` (todos los pedidos de todas las
> cuentas, solo Administrador — es el historial de ventas que usa la
> pantalla de administración) y `GET /api/pedidos/{idPedido}` (un pedido
> puntual; solo su dueño o un Administrador). No están en la lista de 15
> por ser variantes del mismo recurso, pero su permiso sigue la misma regla.

Los pedidos del usuario, del más reciente al más viejo, con sus líneas.

El historial vive en `Pedido` y no en `Carrito`: el carrito es transitorio y se
reutiliza, mientras que cada pedido es un comprobante inmutable.

Cada línea conserva el **precio congelado** al momento de la compra. Si el precio
del producto cambia después, el comprobante sigue diciendo lo que el cliente pagó.

---

## Formato único de los errores

Todos los errores, sin importar cuál sea, salen con la misma forma:

```json
{
  "timestamp": "2026-09-24T10:15:30.123",
  "status": 409,
  "error": "Conflict",
  "mensaje": "Ya existe un usuario registrado con el email ana@mail.com",
  "path": "/api/usuarios"
}
```

Cuando el error es de validación, se agrega el detalle por campo:

```json
{
  "status": 400,
  "error": "Bad Request",
  "mensaje": "Hay errores de validacion en los datos enviados",
  "errores": {
    "email": "El email no tiene un formato valido",
    "telefono": "El telefono debe tener exactamente 10 digitos, solo numeros"
  }
}
```

## Los códigos, y por qué cada uno

| | Significa | Ejemplo |
|---|---|---|
| `200` | Salió bien | `GET /api/productos` |
| `201` | Se creó un recurso nuevo | `POST /api/productos` |
| `204` | Salió bien, no hay nada que devolver | `DELETE /api/categorias/3` |
| `400` | El pedido está mal escrito | Falta un campo, JSON roto, id no numérico |
| `401` | No se sabe quién pide esto | Contraseña incorrecta, o falta/venció el token |
| `403` | Se sabe quién pide esto, pero no puede | Un Cliente dando de alta un producto, o pidiendo el carrito de otra cuenta |
| `404` | El recurso no existe | `GET /api/productos/999999` |
| `405` | El recurso existe, el verbo no se permite | `DELETE /api/pedidos/1` |
| `409` | Bien escrito, pero choca con el estado actual | Sin stock, email ya tomado |
| `415` | El `Content-Type` no es el esperado | Body en modo Text en vez de JSON |
| `500` | Falló algo del servidor | Defecto del sistema |

La distinción entre `400` y `409` importa: un `400` no se arregla reintentando
—hay que corregir lo que se manda—, mientras que un `409` puede funcionar más
tarde, por ejemplo si alguien repone stock.
