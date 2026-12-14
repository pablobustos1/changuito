# Guía de defensa

Las preguntas de guía del PDF de la cátedra, respondidas contra el código real de
este proyecto. No son respuestas de manual: cada una apunta a un archivo concreto
que se puede abrir durante la defensa.

> La rúbrica pondera **Comprensión individual al 20%**, el criterio de mayor peso.
> Lo que se evalúa no es que el sistema funcione, sino poder explicar por qué está
> hecho así y poder modificarlo.

---

## Mapa de carpetas y tres recorridos completos (versión integrada)

> Esta sección se agregó en el refactor posterior a la integración con el
> frontend real de `changuito-frontend` (ver `ENDPOINTS.md`). Complementa el
> resto de la guía con el camino completo, clic a base, de tres operaciones
> concretas.

### Carpetas principales — `changuito` (este repo)

| Paquete | Responsabilidad |
|---|---|
| `controller/` | Recibe el HTTP, valida permisos con `ContextoAutenticacion`, delega en un Service |
| `service/` | Las reglas de negocio |
| `repository/` | Interfaces `JpaRepository`, sin SQL a mano |
| `model/` | Entidades `@Entity` |
| `dto/` (+ `dto/request/`) | Lo que viaja hacia afuera/adentro |
| `security/` | `ContextoAutenticacion`, `JwtAuthFilter`, `JwtService` |
| `exception/` | Excepciones del dominio y su traducción a HTTP (`ManejadorGlobalErrores`) |
| `console/` | Segundo cliente de los mismos Services (menú de texto) |

### Carpetas principales — `changuito-frontend`

| Carpeta | Contenido |
|---|---|
| `src/pages/` (+ `admin/`) | Una pantalla por ruta |
| `src/components/` | Piezas reusadas, por dominio (`ui/`, `catalogo/`, `carrito/`, `compra/`, `admin/`) |
| `src/context/` | `AuthContext.jsx`, `CartContext.jsx` |
| `src/services/` | Un archivo por Controller de este repo (`productosService`↔`ProductoController`, `categoriasService`↔`CategoriaController`, `carritoService`↔`CarritoController`, `pedidosService`↔`PedidoController`, `authService`↔`AuthController`, `usuarioService`↔`UsuarioController`) |

### Recorrido 1 — Confirmar una compra y verla en los dos historiales

1. Frontend: `src/pages/FinalizarCompra.jsx`, función `manejarSubmit` →
   `pedidosService.confirmar(idUsuario, { direccion })` →
   **`POST /api/pedidos/usuario/{idUsuario}`**.
2. **`PedidoController.confirmar`** — valida
   `ContextoAutenticacion.exigirPropio(idUsuario)` (ni siquiera un
   Administrador puede confirmar el carrito de otra cuenta), delega en
   **`PedidoService.confirmar(idUsuario, datos)`**.
3. `PedidoService.confirmar`, una sola `@Transactional`: valida el carrito
   (`validarDisponibilidadDeTodoElCarrito`), arma el pedido con
   `PedidoFactory.crearDesdeCarrito`, lo marca `ESTADO_PAGADO` y lo guarda
   con **`PedidoRepository.save`**; por cada línea descuenta stock con
   `ProductoService.descontarStock` y registra un `MovimientoStock` de
   salida con `MovimientoStockService.registrarSalida`; por último vacía el
   carrito (`Carrito.vaciar()` + `CarritoRepository.save`).
4. **Historial del comprador**: frontend `src/pages/MisPedidos.jsx` →
   `pedidosService.listarPorUsuario` → **`GET /api/pedidos/usuario/{idUsuario}`**
   → **`PedidoController.historial`** → **`PedidoService.historial`** →
   **`PedidoRepository.findByUsuario_IdUsuarioOrderByFechaDesc`**.
5. **Historial del administrador**: frontend
   `src/pages/admin/ListadoPedidos.jsx` → `pedidosService.listarTodos` →
   **`GET /api/pedidos`** → **`PedidoController.listarTodos`** (exige
   `exigirAdministrador()`) → **`PedidoService.listarTodos`** →
   **`PedidoRepository.findAllByOrderByFechaDesc`** (mismo orden que el
   historial de un usuario).

Se valida: permisos en `ContextoAutenticacion`; stock/disponibilidad de
cada línea en `validarDisponibilidadDeTodoElCarrito` antes de tocar nada.
Se guarda/consulta: `Pedido`, `DetallePedido` (precio congelado) y un
`MovimientoStock` por línea vendida.

### Recorrido 2 — Editar el perfil

1. Frontend: `src/pages/MiPerfil.jsx`, función `manejarSubmitDatos` →
   `AuthContext.actualizarPerfil(datos)` →
   `usuarioService.actualizarPerfil(idUsuario, datos)` →
   **`PUT /api/usuarios/{idUsuario}`**.
2. **`UsuarioController.actualizarPerfil`** — valida
   `exigirPropioOAdministrador(id)`, delega en
   **`UsuarioService.actualizarPerfil(id, datos)`**.
3. `UsuarioService.actualizarPerfil` busca la entidad con `buscarEntidad(id)`,
   pisa nombre/apellido/teléfono (nunca email ni rol) y guarda con
   **`UsuarioRepository.save`**.

Cambio de contraseña: mismo patrón, `UsuarioController.cambiarContrasena` →
`UsuarioService.cambiarContrasena`, que valida la contraseña actual con
`PasswordEncoder.matches` antes de guardar la nueva con
`passwordEncoder.encode`.

Recuperación por mail (la otra mitad de este recorrido, sin sesión):
`AuthController.olvideContrasena` → `RestablecerContrasenaService.solicitar`
(genera un token de 256 bits, guarda su hash SHA-256 en
`TokenResetContrasena`, lo manda por `EmailService.enviarLinkDeReset`) y
`AuthController.restablecerContrasena` → `RestablecerContrasenaService.restablecer`
(verifica el hash y que el token no esté usado ni vencido, fija la
contraseña nueva).

### Recorrido 3 — Dar de baja un producto desde el admin

1. Frontend: `src/pages/admin/ListadoProductos.jsx`, función
   `confirmarEliminacion` → `productosService.eliminar(idProducto)` →
   **`DELETE /api/productos/{idProducto}`**.
2. **`ProductoController.darDeBaja`** — exige
   `ContextoAutenticacion.exigirAdministrador()`, delega en
   **`ProductoService.darDeBaja(id)`**.
3. `ProductoService.darDeBaja` busca la entidad, rechaza si ya estaba de
   baja, pone `disponible = false` y guarda con **`ProductoRepository.save`**
   — nunca borra la fila: los `DetallePedido` de comprobantes ya emitidos
   la referencian.

### Recorrido 3b — Reactivar un producto desactivado

1. Frontend: `src/pages/admin/ListadoProductos.jsx` (botón "Activar" en la
   fila de un producto con `disponible: false`) → `productosService.activar(id)`
   → **`PATCH /api/productos/{id}/activar`**.
2. **`ProductoController.activar`** — exige
   `ContextoAutenticacion.exigirAdministrador()`, delega en
   **`ProductoService.activar(id)`**.
3. `ProductoService.activar` busca la entidad, rechaza con 409 si ya estaba
   disponible o si el stock está en cero (no tiene sentido publicar algo sin
   stock), pone `disponible = true` y guarda con `ProductoRepository.save`.

Mientras un producto está desactivado, dos pantallas lo frenan ademas del
botón: `ModificarProducto.jsx` muestra un aviso en vez del formulario, y el
propio `ProductoService.actualizar` rechaza el `PUT` con 409 aunque alguien
entre por URL directa — la regla está en el Service, no solo en la pantalla.

---

## Arquitectura

**¿Por qué dividieron el proyecto en estas capas?**

Porque cada una tiene un motivo distinto para cambiar. Si mañana se cambia de
MySQL a PostgreSQL, cambia la configuración del dialecto y nada más. Si se agrega
un front-end, cambian los Controllers. Si cambia una regla de negocio, cambia un
Service. Mezcladas, cualquiera de esos tres cambios tocaría todo el sistema.

En este proyecto hay una prueba concreta de que la división funciona: **hay dos
capas de presentación** —la API REST en `controller/` y el menú en `console/`— y
las dos usan exactamente los mismos Services. Ni una regla de negocio está
escrita dos veces.

**¿Qué responsabilidad tiene cada capa?**

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Modelo | `model/` | Las entidades del dominio y su mapeo a tablas |
| Persistencia | `repository/` | Acceso a datos. Interfaces, sin SQL escrito a mano |
| Negocio | `service/` | Las reglas. No sabe que existe HTTP |
| Comunicación | `controller/` | Traduce HTTP. No valida reglas |
| Presentación | `console/` | Menú de texto. Segundo cliente de los Services |
| Transferencia | `dto/` | Lo que viaja hacia afuera y hacia adentro |
| Errores | `exception/` | Excepciones del dominio y su traducción a HTTP |

**¿Qué ocurriría si colocáramos toda la lógica en el Controller?**

Tres cosas concretas en este proyecto:

1. El menú de consola tendría que reimplementar cada regla —el cálculo del total,
   la validación de stock, el congelamiento de precios— y las dos versiones se
   irían separando con cada cambio.
2. No se podría probar la lógica sin levantar un servidor web. Los 14 tests
   unitarios de `DtoTest` y `ManejadorGlobalErroresTest` no necesitan ni base ni
   contexto de Spring.
3. `PedidoService.confirmar` tiene siete pasos bajo una transacción. En un
   Controller, la transacción abarcaría también la serialización de la respuesta.

**¿Dónde debería estar una regla de negocio y por qué?**

En el Service. Ejemplo verificable: `ProductoService.descontarStock` está en
`ProductoService` y no en `PedidoService`, que es quien lo llama. La razón es que
la regla "al llegar a cero, el producto se despublica" tiene que aplicarse
**siempre** que baje el stock. Si la resta estuviera repartida entre los Services
que tocan stock, habría que acordarse de aplicarla en cada uno.

**¿Qué componente debería modificarse si cambiamos el motor de base de datos?**

`application.properties`: la URL, el driver y el dialecto. Las entidades usan
anotaciones JPA estándar y los repositories son interfaces de Spring Data — no
hay una sola consulta SQL escrita a mano en el proyecto.

La salvedad honesta: `schema_almacen.sql` sí es específico de MySQL (`AUTO_INCREMENT`,
`ENGINE`), así que habría que traducirlo. Pero el código Java no cambia.

---

## MVC

**¿Dónde está el Model en su aplicación?**

En `model/`: las 14 entidades `@Entity`. Cada una se corresponde con una tabla de
`schema_almacen.sql`.

**¿Cuál es la responsabilidad del Controller?**

Recibir la petición, delegar en un Service y armar la respuesta con su código de
estado. Nada más. Ningún Controller de este proyecto tiene un `try/catch`, ni
consulta un repository, ni valida una regla.

**¿Qué diferencia hay entre Controller y Service?**

El Controller sabe de HTTP y no sabe de negocio. El Service sabe de negocio y no
sabe de HTTP.

Se ve en las excepciones: `RecursoNoEncontradoException` no menciona `404` ni
conoce la clase `HttpStatus`. Dice que un recurso no existe. La traducción a 404
la hace `ManejadorGlobalErrores`, que es la única clase del proyecto donde una
regla de negocio se convierte en un código de estado.

Y por eso el menú de consola puede capturar esa misma excepción y traducirla a un
mensaje en pantalla. Si cargara un `HttpStatus` adentro, la consola arrastraría un
concepto inútil para ella.

**¿Por qué la View no debería acceder directamente a la base de datos?**

Porque las reglas dejarían de estar garantizadas. Si el menú consultara la base
directamente para descontar stock, se saltearía la validación de stock negativo,
el despublicado automático al llegar a cero y el registro del `MovimientoStock`.
La base no puede hacer cumplir esas tres cosas; el Service sí.

---

## DAO

**¿Qué problema resuelve DAO?**

Separar el acceso a datos de la lógica de negocio, para que un Service no tenga
consultas mezcladas con reglas.

**¿DAO y ORM son lo mismo?**

**No.** Son dos cosas de niveles distintos:

- **DAO** es un *patrón*: una interfaz que abstrae el acceso a datos. En su forma
  clásica, con una implementación escrita a mano que arma `PreparedStatement` y
  recorre un `ResultSet`.
- **ORM** es una *tecnología*: mapea objetos a tablas. Hibernate, en este caso.

En este proyecto el patrón se llama **Repository**, no DAO, y está resuelto con
Spring Data JPA sobre el ORM. **No hay ninguna clase `XxxDAOImpl`**: la
implementación la genera Spring en tiempo de ejecución, por proxy, a partir de la
interfaz. Está explicado en `repository/package-info.java`.

**¿Qué responsabilidad tiene?**

Ejecutar las consultas y devolver entidades. Nada de reglas.

**¿Qué ocurriría si elimináramos esta capa?**

Cada Service tendría el `EntityManager` adentro y consultas mezcladas con reglas.
No se podría razonar sobre ninguna de las dos por separado, ni cambiar la forma de
consultar sin tocar la lógica.

---

## ORM

**¿Qué significa Object-Relational Mapping?**

Traducir entre dos modelos incompatibles: objetos con referencias y herencia, y
tablas con filas y claves foráneas. `producto.getCategoria()` se convierte en un
JOIN; `productoRepository.save(p)` en un `INSERT` o un `UPDATE`.

**¿Qué relación existe entre una Entity y una tabla?**

Una entidad se mapea a una tabla y cada instancia a una fila. En este proyecto el
mapeo es explícito porque **la base ya existía**: `@Table(name = "PRODUCTO")` y
`@Column(name = "idProducto")` en cada campo.

Caso concreto: la clase se llama `ProductoProveedor` pero la tabla es
`PRODUCTOXPROVEEDOR`. Sin el `@Table`, Hibernate buscaría una tabla que no existe.

**¿Qué representa una relación `@OneToMany`?**

Que una fila del lado "uno" se relaciona con varias del lado "muchos". En este
proyecto hay exactamente tres, y las tres son **composiciones** (el rombo negro
del diagrama): `Carrito → DetalleCarrito`, `Pedido → DetallePedido`,
`PedidoProveedor → DetallePedidoProveedor`.

Que sean composiciones se traduce en dos configuraciones:
- `cascade = ALL` — guardar el padre guarda los hijos.
- `orphanRemoval = true` — sacar un hijo de la colección lo borra de la base.

Esa es la traducción a código de "el detalle no existe sin el padre".

**¿Qué ventajas tiene utilizar ORM?**

No escribir SQL repetitivo, trabajar con objetos en vez de `ResultSet`, y que
cambiar de motor no obligue a reescribir consultas.

**¿Qué problemas puede generar una mala utilización del ORM?**

Tres que aparecieron **realmente** durante el desarrollo de este proyecto:

1. **La estrategia de nombres.** Spring Boot usa por defecto
   `CamelCaseToUnderscoresNamingStrategy`, que convierte los nombres a snake_case
   y minúsculas — incluso los declarados a mano. `@Table(name = "CATEGORIA")`
   terminaba buscando una tabla `categoria`, que en MySQL sobre Linux no es lo
   mismo. Se detectó con una corrida de `ddl-auto=validate` que falló con
   `Schema-validation: missing table [categoria]`. Se resolvió con
   `PhysicalNamingStrategyStandardImpl`.

2. **El problema N+1.** Todos los `@ManyToOne` están en `FetchType.LAZY`. El valor
   por defecto es `EAGER`: traer un pedido arrastraría su usuario, su medio de
   pago, y por cada línea el producto y la categoría del producto, en la misma
   consulta.

3. **`open-in-view`.** Por defecto Spring Boot deja abierta la sesión de Hibernate
   hasta terminar de renderizar la respuesta, lo que permite cargar una relación
   LAZY desde el Controller. Eso esconde consultas en una capa que no debería
   consultar nada. Está en `false`, y por eso los Services devuelven DTOs ya
   armados.

Y un cuarto, de mapeo: las columnas `fecha` tienen `DEFAULT CURRENT_TIMESTAMP`,
pero ese default **solo actúa si la columna no aparece en el INSERT**, y Hibernate
siempre la incluye. Sin asignar la fecha en Java, intentaría insertar `NULL` en
una columna `NOT NULL`.

---

## SQL

**¿Por qué esta tabla tiene esa clave primaria?**

Todas usan una clave sustituta `INT AUTO_INCREMENT`. No se usó una clave natural
—por ejemplo el email en `USUARIO`— porque las claves naturales cambian: si alguien
cambia su email, habría que actualizar cada fila que lo referencia.

En Java se mapea con `@GeneratedValue(strategy = IDENTITY)`, que es el que se
corresponde con `AUTO_INCREMENT`. El tipo es `Integer` y no `int` para que una
entidad no persistida tenga el id en `null` y no en `0`.

**¿Qué relación existe entre estas tablas?**

Las 14 de `DISEÑO.md` §3. Las más importantes:
- `PRODUCTO → CATEGORIA`: un producto pertenece a una categoría.
- `PEDIDO → USUARIO`: sobre esta relación se arma el historial.
- `DETALLEPEDIDO → PEDIDO` y `→ PRODUCTO`: la línea pertenece al pedido y
  referencia un producto.
- `PRODUCTOXPROVEEDOR`: clase asociativa que resuelve el N:N entre producto y
  proveedor. Es una entidad y no un `@ManyToMany` porque tiene atributo propio,
  `precioCompra`: el mismo producto cuesta distinto según quién lo provea, y una
  tabla intermedia generada por el ORM no puede llevar columnas extra.

**¿Qué sucede cuando eliminás este registro?**

Depende de cuál, y las diferencias son decisiones de diseño:

| Entidad | Qué pasa | Por qué |
|---|---|---|
| `Producto` | **Baja lógica** | Los `DetallePedido` de comprobantes emitidos lo referencian |
| `Proveedor` | **Baja lógica** | Puede tener órdenes de compra históricas |
| `Categoria` | Borrado físico, **rechazado con 409** si tiene productos | La FK lo impediría; preguntar antes da un mensaje que se entiende |
| `Pedido` | **No se puede** | Es un comprobante. La ruta responde 405 |
| `DetalleCarrito` | Se borra solo | `orphanRemoval` de la composición |

**¿Dónde se está realizando realmente la persistencia?**

En MySQL. Hibernate traduce; la base guarda. Se puede ver el SQL generado poniendo
`spring.jpa.show-sql=true`, que está activo por defecto salvo en el perfil
`consola`.

---

## HTTP / API

**¿Qué diferencia hay entre GET y POST?**

GET consulta y no modifica nada; POST crea. Y hay una diferencia de efecto: POST
dos veces crea dos recursos, GET dos veces devuelve lo mismo.

Un detalle del proyecto que vale la pena: **el login es POST aunque solo
consulte**. Las credenciales viajan en el cuerpo; con GET irían en la URL y
terminarían en el historial del navegador y en los logs de acceso del servidor.

**¿Por qué utilizaron este endpoint?**

Ejemplos con su razón:

- `GET /productos` contra `GET /productos/todos` — son **dos rutas y no un flag**
  porque son dos vistas con propósito distinto: el cliente no debería poder pedir
  la del administrador cambiando un query param. En cambio
  `GET /proveedores?incluirInactivos=true` **sí** es un flag, porque ahí las dos
  vistas son del administrador.
- `POST /pedidos/usuario/{id}` — la confirmación crea un pedido, así que el
  recurso es `/pedidos`.
- `PATCH /productos/{id}/activar` — PATCH y no PUT porque cambia un solo aspecto
  del recurso, no lo reemplaza.
- El `{idUsuario}` en las rutas del carrito es consecuencia de no tener sesión.
  Con JWT saldría del token y desaparecería de la URL.

**¿Qué significa un HTTP 404?**

Que el recurso pedido no existe. La petición estaba bien formada.

Conviene tener clara la diferencia con el 409, que es la que más se usa acá:

| | Significa | Ejemplo del proyecto |
|---|---|---|
| **400** | El pedido está mal escrito | Falta un campo, precio en cero, JSON roto |
| **401** | No sé quién sos | Contraseña incorrecta |
| **404** | El recurso no existe | `GET /productos/999999` |
| **405** | El recurso existe, el verbo no se permite | `DELETE /pedidos/3` |
| **409** | Todo bien, pero choca con el estado actual | Sin stock, email ya tomado |
| **500** | Se rompió algo nuestro | Único que culpa al servidor |

El 409 y el 400 se confunden fácil. La diferencia: un 400 no se arregla
reintentando, un 409 quizás sí —si alguien repone stock, la misma petición
funciona.

**¿Qué información viaja en el request?**

El método, la ruta, los query params, las cabeceras (acá `Content-Type:
application/json`) y el cuerpo. Los DTO de `dto/request/` definen exactamente qué
se acepta en el cuerpo, y sus anotaciones de Bean Validation lo verifican antes de
que el método del Controller se ejecute.

**¿Qué devuelve el servidor?**

Un código de estado, cabeceras y un cuerpo JSON. Los 201 incluyen la cabecera
`Location` con la URL del recurso creado. Los 204 no tienen cuerpo. Todos los
errores salen con el mismo formato, `ErrorResponse`, para que un cliente pueda
procesarlos sin averiguar primero cuál fue.

**¿Qué formato de archivo usamos y por qué no otro?**

JSON. Es liviano, lo parsea JavaScript nativamente —lo que importa para la Etapa
2— y Spring lo serializa solo con Jackson. XML sería más verboso y necesitaría
configuración extra sin aportar nada acá.

---

## Diseño

**¿Qué patrón están utilizando?**

Tres, y los tres resuelven un problema concreto de este proyecto:

1. **Repository** (`repository/`) — 14 interfaces `JpaRepository`. Abstrae el
   acceso a datos.
2. **DTO** (`dto/`) — objetos de transferencia con su `desdeEntidad` estático.
3. **Factory** (`service/PedidoFactory`) — construye el pedido desde el carrito.

**Strategy y Observer no están en esta entrega.** Strategy se justificaba con los
medios de pago, que quedaron fuera de alcance: sin algoritmos de cobro que
intercambiar, montar la estructura sería andamiaje vacío. Observer se justificaba
con el ciclo completo de reposición de proveedores, también fuera de alcance; el
descuento de stock al confirmar se implementa directo en `PedidoService`.

**¿Por qué eligieron ese patrón? ¿Qué problema solucionaría?**

- **Repository** — sin él, cada Service tendría el `EntityManager` adentro. Los
  Services dependen de una interfaz, no de una implementación con SQL: es
  inversión de dependencias.
- **DTO** — resuelve tres cosas a la vez: `UsuarioDTO` no tiene dónde poner la
  contraseña, con `open-in-view=false` devolver una entidad con relaciones LAZY
  falla al serializar, y el contrato de la API queda desacoplado del modelo.
- **Factory** — armar un pedido no es instanciar un objeto: hay que recorrer las
  líneas, congelar precios, recalcular subtotales y sumar el total. Es lógica de
  creación no trivial (GRASP Creator), y tenerla aparte evita que
  `PedidoService.confirmar` sea un método de cincuenta líneas.

**¿Podrían haberlo hecho de otra manera?**

Sí, y conviene decir cuál era la alternativa:

- En vez de Repository, DAOs manuales con JDBC. Funcionaría, pero serían cientos
  de líneas de `PreparedStatement` para lo que Spring Data resuelve declarando una
  interfaz.
- En vez de DTOs, exponer las entidades con `@JsonIgnore` sobre la contraseña.
  Resolvería el ocultamiento pero no el lazy-loading, y ataría el JSON al modelo.
- En vez de Factory, armar el pedido dentro de `PedidoService`. Funcionaría; sería
  un método largo con dos responsabilidades.

**¿Qué ventaja aporta esta decisión?**

La prueba más concreta: **agregar el menú de consola no requirió tocar una sola
línea de lógica de negocio**. Se escribieron tres clases de presentación en
`console/` que llaman a los mismos Services que la API REST. Si la lógica hubiera
estado en los Controllers, habría habido que reescribirla entera.

---

## El mapeo que pide el material de la cátedra

La diapositiva de "Mapeo de Endpoints" pide relacionar los métodos del DAO con
los verbos HTTP. Este es el cuadro con nuestro código:

| Método del Service | Verbo | Endpoint | Qué hace |
|---|---|---|---|
| `listarCatalogo()` | GET | `/api/productos` | Lista completa |
| `obtener(id)` | GET | `/api/productos/{id}` | Uno por id |
| `crear(request)` | POST | `/api/productos` | Crea. 201 + `Location` |
| `actualizar(id, request)` | PUT | `/api/productos/{id}` | Reemplaza |
| `darDeBaja(id)` | DELETE | `/api/productos/{id}` | 204 |

Y el desafío de la diapositiva —"si tenían `buscarPorPrecioMayorA(double)`,
¿cómo lo expondrían?"— está resuelto en dos lugares del proyecto con
`@RequestParam`: `/api/productos?idCategoria=1` y
`/api/productos/stock?umbral=5`.

## Los códigos de estado que pide el material

| Código | Cómo reproducirlo en la demo |
|---|---|
| **201** | `POST /api/productos` con un body válido |
| **204** | `DELETE /api/categorias/{id}` |
| **400** | Borrar una coma del JSON del Body — el ejercicio exacto de la cátedra |
| **415** | Poner el Body en modo **Text** en vez de JSON |
| **401** | `POST /api/auth/login` con la contraseña mal |
| **404** | `GET /api/productos/999999` |
| **405** | `DELETE /api/pedidos/1` |
| **409** | Agregar al carrito más unidades de las que hay |

## Preguntas que conviene tener preparadas

Cosas del proyecto que un evaluador atento va a notar.

**¿Por qué las entidades son clases y los DTO son records?**

Porque JPA necesita instanciar la entidad por reflexión y poblarla: exige
constructor sin argumentos y setters. Un DTO es lo contrario — se construye una
vez, completo, y no debería mutar. El `record` da campos finales y ningún setter.

**¿Por qué hay un DTO que no está en `DISEÑO.md`?**

`MovimientoStockDTO`. Es técnicamente necesario: la entidad tiene una relación
LAZY con `Producto` y con `open-in-view=false` no se puede serializar. `Categoria`
y `Proveedor` sí se exponen como entidades porque no tienen relaciones que
resolver — la diferencia no es de criterio sino de necesidad.

**¿Por qué modificaron el esquema si dijeron que no se tocaba?**

Dos columnas, las dos porque una regla las necesitaba y no tenían dónde vivir:

- `PRODUCTO.disponible` — `DISEÑO.md` §4 pide baja lógica y
  `CONTEXTO_NEGOCIO.md` §5 pide marcar el producto como no disponible al agotarse.
- `PROVEEDOR.activo` — la baja de proveedores también se resolvió como lógica.

Se llaman distinto porque no son el mismo concepto: `disponible` indica si el
producto se puede comprar y lo apagan dos cosas (la baja del admin y el stock en
cero); `activo` indica solo si se sigue operando con el proveedor.

**¿Cómo garantizan que el stock nunca quede negativo?**

Se valida antes de descontar, en dos momentos: al agregar al carrito (informativo)
y al confirmar (decisivo). Y toda la confirmación corre en una transacción: si
falla la tercera línea, no queda nada a medio hacer. Hay un test,
`elRechazoNoDejaRastro`, que verifica exactamente eso.

**¿Por qué el carrito no reserva stock?**

Porque dos personas mirando el mismo producto sin intención real de comprar
bloquearían mercadería. La validación real ocurre al confirmar, que es el momento
en que la compra es intencional. Hay un test, `agregarNoDescuentaStock`, que
comprueba que tras agregar 4 unidades el stock sigue en 10.

**¿Por qué las rutas llevan `/api`?**

Para separar la API de cualquier recurso que el servidor sirva por fuera de
ella. Hoy conviven con la documentación en `/docs` y `/v3/api-docs`, y en la
Etapa 2, cuando el front-end se sirva desde el mismo host, el prefijo evita que
una ruta de la interfaz choque con una de la API. Es además la convención que
usa el material de la cátedra.

**Si te piden modificar algo en vivo**

Lo más probable es que sea una regla de negocio. La respuesta casi siempre está en
un Service:

| Pedido | Dónde |
|---|---|
| Cambiar cuándo un producto deja de estar disponible | `ProductoService.descontarStock` |
| Cambiar cómo se calcula el total del carrito | `CarritoService.recalcular` |
| Cambiar el estado con que nace un pedido | `PedidoService.ESTADO_PAGADO` |
| Agregar una validación a un campo de entrada | El record de `dto/request/` |
| Cambiar el código HTTP de un error | `ManejadorGlobalErrores` |
| Agregar un filtro de búsqueda | Un método nuevo en el repository, por nombre |
