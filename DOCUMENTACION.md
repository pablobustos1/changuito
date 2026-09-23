# Documentación técnica — Back-end del Almacén

Bitácora de desarrollo de la Etapa 1. Se completa a medida que avanza el proyecto:
cada paso deja acá qué se construyó, qué responsabilidad tiene cada clase y por qué
se decidió así, con la referencia al documento que respalda la decisión.

Cubre el criterio *Documentación y justificación técnica* de la rúbrica y sirve de
base para el criterio *Comprensión individual*, que es el de mayor peso.

---

## Índice de pasos

| Paso | Contenido | Estado |
|---|---|---|
| 0 | Andamiaje del proyecto y conexión a la base | ✅ Completo |
| 1 | Entidades sin dependencias | ✅ Completo |
| 2 | Entidades con dependencias | ✅ Completo |
| 3 | Repositories (patrón Repository) | ✅ Completo |
| 4 | DTOs | ✅ Completo |
| 5 | Manejo de errores y validación | ✅ Completo |
| 6 | CRUD de Categoria y Proveedor | ✅ Completo |
| 7 | Usuario y login | ✅ Completo |
| 8 | Producto: ABM, catálogo y stock | ✅ Completo |
| 9 | Carrito: agregar, quitar, total | ✅ Completo |
| 10 | Confirmación de pedido y descuento de stock | ✅ Completo |
| 11 | Datos semilla | ✅ Completo |
| 12 | Menú de consola | ✅ Completo |
| 13 | Colección Postman y documentación final | ✅ Completo |

---|---|---|
| 0 | Andamiaje del proyecto y conexión a la base | ✅ Completo |
| 1 | Entidades sin dependencias | ✅ Completo |
| 2 | Entidades con dependencias | ✅ Completo |
| 3 | Repositories (patrón Repository) | Pendiente |
| 4 | DTOs (patrón DTO) | Pendiente |
| 5 | Manejo de errores y validación | ✅ Completo |
| 6 | CRUD estándar: Rol, Categoria, MedioPago, Proveedor | Pendiente |
| 7 | Usuario y ProductoProveedor | Pendiente |
| 8 | Producto | Pendiente |
| 9 | Infraestructura de eventos (patrón Observer) | Pendiente |
| 10 | Estrategias de pago (patrón Strategy) | Pendiente |
| 11 | Carrito | Pendiente |
| 12 | PedidoFactory y PedidoService (patrón Factory) | Pendiente |
| 13 | PedidoProveedor y MovimientoStock | Pendiente |
| 14 | Datos semilla y colección Postman | Pendiente |
| 15 | Documentación final y guía de defensa | Pendiente |

---

## Alcance de la Etapa 1

El alcance funcional lo acotó la cátedra a los casos de uso principales:

**Cliente** — ver productos, agregar al carrito, ver el total, confirmar o
descartar el carrito. Sin medios de pago: al confirmar, el pedido queda
directamente como pagado.

**Administrador** — alta, modificación y baja de productos; alta, baja y
consulta de proveedores; visualización de stock.

Quedan fuera de esta entrega el ciclo de reposición vía `PedidoProveedor`, la
relación `ProductoProveedor` y la selección de medio de pago.

### Dos capas de presentación sobre la misma lógica

La entrega se demuestra por consola, pero la consigna exige endpoints HTTP y la
rúbrica los pondera. Se hacen las dos: un menú de consola y una API REST, ambos
consumiendo los mismos Services.

No es trabajo duplicado — la lógica de negocio se escribe una sola vez. Y es la
mejor demostración posible de por qué el proyecto está dividido en capas: dos
presentaciones distintas sobre la misma lógica, sin tocar una línea de ella.

### Patrones de diseño en esta entrega

La cátedra no los exige para la Etapa 1. Quedan igual los que surgen
naturalmente de la arquitectura —**Repository** en la capa de datos, **DTO** en
la de comunicación y **Factory** para armar el pedido desde el carrito— porque
resuelven un problema real acá y no agregan código de más.

**Strategy queda fuera**: sin selección de medio de pago no hay algoritmos de
cobro que intercambiar, y montar la estructura sin caso de uso sería andamiaje
vacío. Se incorpora cuando se agreguen los medios de pago.

**Observer queda fuera por ahora**: el descuento de stock al confirmar un pedido
se implementa directo en `PedidoService`. El ciclo completo de eventos tenía
sentido con la reposición de proveedores, que quedó fuera de alcance.

### Medio de pago predeterminado

`PEDIDO.idMedioPago` es `NOT NULL` y esta entrega no tiene selección de medio de
pago. Se siembra una única fila, **Transferencia**, que usan todos los pedidos.
No se modifica el esquema: la Etapa 2 solo agrega filas.

**Las entidades se modelan completas de todos modos.** Las tablas ya existen en
`schema_almacen.sql`, la rúbrica puntúa el modelado del dominio y del ORM, y
dejar tablas sin su entidad se leería como un modelo incompleto. El recorte de
alcance se aplica en las capas de servicio y presentación, no en el modelo.

## Decisiones transversales

Decisiones tomadas una vez y que condicionan todo el resto del desarrollo.

### El esquema manda sobre las entidades

`spring.jpa.hibernate.ddl-auto=none`. Hibernate no genera ni altera tablas: el
esquema es el que define `schema_almacen.sql` y las entidades se mapean contra
él. Si una entidad no coincide con su tabla, el error aparece al usarla, no se
"arregla" solo modificando la base.

La consecuencia práctica: donde el nombre de la clase o del atributo no coincida
con el de la tabla o la columna, hay que declararlo explícitamente con `@Table` y
`@Column`. Los tres casos de este proyecto están listados más abajo.

### Columna `disponible` agregada a `PRODUCTO`

Única modificación al esquema original. Tres reglas la necesitaban y ninguna
tenía dónde guardarse:

- `DISEÑO.md` §4 — el Delete de Producto es baja lógica, no borrado físico.
- `CONTEXTO_NEGOCIO.md` §5, Evento 2 — al llegar a stock 0 el producto "se marca
  como no disponible".
- `CONTEXTO_NEGOCIO.md` §3.2 — el cliente ve el catálogo de productos *habilitados*.

La alternativa era derivar la disponibilidad de `stockActual > 0`, pero entonces
dar de baja un producto obligaría a ponerle stock 0, lo cual es falso
contablemente y además dispararía el evento de stock agotado, que es un evento
distinto con otra reacción. Son dos conceptos separados y necesitan dos campos.

### Columna `activo` agregada a `PROVEEDOR`

Segunda y última modificación al esquema. La baja de proveedores se resolvió
como baja lógica: sin esta columna no habría dónde registrar que se dejó de
trabajar con un proveedor sin perder su historial de órdenes de compra.

Se llama `activo` y no `disponible` porque **no es el mismo concepto** que
`PRODUCTO.disponible`. Aquél indica si el producto se puede comprar, y lo apagan
dos cosas distintas —la baja del administrador y el stock en cero—. Éste indica
únicamente si se sigue operando con el proveedor. Nombrarlos igual sugeriría una
simetría que no existe.

### Contraseñas con BCrypt

Se guarda el hash, nunca la contraseña. Se usa `spring-security-crypto` suelto,
**no** `spring-boot-starter-security`: interesa el algoritmo de hashing, no la
cadena de filtros de seguridad, que bloquearía los endpoints y haría imposible
probarlos con Postman. El hash de BCrypt ocupa 60 caracteres, holgado dentro del
`VARCHAR(255)` de la columna.

### Configuración externalizada

La consigna establece como condición fundamental que la solución no quede atada a
una ejecución local. Por eso host, puerto, credenciales, puerto del servidor y
orígenes CORS se leen de variables de entorno con default para localhost. Mover el
servidor a otra máquina es cambiar variables, no recompilar.

### Estrategia de nombres físicos del ORM

`spring.jpa.hibernate.naming.physical-strategy=PhysicalNamingStrategyStandardImpl`.

Spring Boot usa por defecto `CamelCaseToUnderscoresNamingStrategy`, que convierte
los nombres a snake_case y minúsculas — y lo hace **también con los nombres
declarados a mano**. Con esa estrategia, `@Table(name = "CATEGORIA")` termina
buscando una tabla `categoria` y `@Column(name = "idCategoria")` una columna
`id_categoria`. Ninguna de las dos existe.

Se detectó ejecutando una validación de esquema, que falló con
`Schema-validation: missing table [categoria]`. MySQL sobre Linux distingue
mayúsculas en los nombres de tabla, así que `categoria` y `CATEGORIA` no son la
misma cosa.

La estrategia estándar usa los nombres textualmente, que es lo que corresponde
cuando el esquema ya existe y las entidades se mapean contra él. Es el caso
clásico de "mala utilización del ORM": el framework tenía una convención propia
y la imponía por encima de lo declarado.

### Sin Lombok

Las entidades llevan sus constructores, getters y setters escritos. Lombok los
generaría en tiempo de compilación, pero entonces no estarían en el código: en
una evaluación donde hay que explicar la responsabilidad de cada clase y
modificar código en vivo, conviene que todo lo que el programa hace esté a la
vista.

### Asociaciones en un solo sentido

`DISEÑO.md` §3 define las relaciones con flecha: `Producto[*] → Categoria[1]`,
`Usuario[*] → Rol[1]`. La flecha marca quién conoce a quién. Por eso `Categoria`
no tiene una colección de productos ni `Rol` una de usuarios: la clave foránea
vive del lado que apunta, y ninguna regla de negocio necesita recorrer la
relación al revés.

Una relación bidireccional obliga a mantener los dos lados sincronizados a mano
y es una fuente habitual de bugs y de consultas N+1. Solo se declaran los
`@OneToMany` de las tres composiciones (Carrito, Pedido, PedidoProveedor con sus
detalles), donde el padre sí necesita gobernar el ciclo de vida de los hijos.

### Desajustes conocidos entre documentos y esquema

| Dónde | Documento dice | Base dice | Resolución |
|---|---|---|---|
| Clase asociativa | `ProductoProveedor` | tabla `PRODUCTOXPROVEEDOR` | `@Table(name = "PRODUCTOXPROVEEDOR")` |
| Contraseña de usuario | atributo `contraseña` | columna `contrasena` | Campo Java `contrasena` + `@Column(name = "contrasena")`. No se usa `ñ` en un identificador Java |
| Cardinalidad de Carrito | tabla de relaciones marca `Carrito[1] → Usuario[1]`, pero la entidad declara `@ManyToOne` | sin restricción `UNIQUE` en `idUsuario` | Se respeta `@ManyToOne` como indica la definición de la entidad. La regla "un carrito activo por usuario" (`CONTEXTO_NEGOCIO.md` §6) la garantiza `CarritoService`, no la base |

---

## Paso 0 — Andamiaje del proyecto y conexión a la base

### Qué se hizo

Se creó el proyecto Maven, se configuró la conexión a MySQL, se cargó el esquema y
se verificó que el servidor arranca y responde por HTTP.

### Archivos creados

| Archivo | Responsabilidad |
|---|---|
| `pom.xml` | Dependencias y configuración de build |
| `src/main/java/com/tpo/almacen/AlmacenApplication.java` | Punto de entrada |
| `src/main/java/com/tpo/almacen/config/CorsConfig.java` | Orígenes habilitados para el front-end |
| `src/main/java/com/tpo/almacen/config/OpenApiConfig.java` | Metadatos de la documentación de la API |
| `src/main/java/com/tpo/almacen/config/PasswordConfig.java` | Bean `PasswordEncoder` (BCrypt) |
| `src/main/resources/application.properties` | Conexión, JPA, servidor, CORS, Swagger |
| `README.md` | Instalación y puesta en marcha |
| `DOCUMENTACION.md` | Este documento |
| `.gitignore` | Exclusiones de Git |

### Archivo modificado

`schema_almacen.sql` — se agregó la columna `disponible BOOLEAN NOT NULL DEFAULT TRUE`
a la tabla `PRODUCTO`. La justificación está en Decisiones transversales.

### Por qué cada dependencia

| Dependencia | Para qué | Capa |
|---|---|---|
| `spring-boot-starter-web` | Tomcat embebido, `@RestController`, serialización JSON | Comunicación |
| `spring-boot-starter-data-jpa` | Hibernate como ORM + Spring Data JPA, que resuelve el patrón Repository | Persistencia |
| `spring-boot-starter-validation` | Bean Validation sobre los datos de entrada (requerimiento 8) | Comunicación |
| `mysql-connector-j` | Driver JDBC `com.mysql.cj.jdbc.Driver`. Versión 9.7.0, gestionada por el parent | Persistencia |
| `spring-security-crypto` | BCrypt. Solo la librería de hashing | Lógica de negocio |
| `springdoc-openapi-starter-webmvc-ui` | Documentación automática de endpoints (requerimiento 11) | Comunicación |

Sobre la versión de springdoc: se usa la línea **2.9.1** y no la 3.x porque
springdoc 3 ya declara como parent a Spring Boot 4.1, incompatible con el 3.5.16
de este proyecto.

### Decisiones de configuración

**`spring.jpa.open-in-view=false`.** Por defecto Spring Boot deja abierta la sesión
de Hibernate hasta que termina de renderizarse la respuesta, lo que permite que una
relación `LAZY` se cargue desde el Controller. Eso esconde consultas en una capa que
no debería consultar nada y provoca el problema N+1. Al desactivarlo, las relaciones
tienen que resolverse dentro del Service. Es exactamente la razón por la que
`DISEÑO.md` §5.2 pide DTOs: el Controller devuelve objetos ya armados, no entidades
a medio cargar.

**`spring.jpa.show-sql=true`.** Deja ver el SQL que genera Hibernate. Útil durante el
desarrollo y para responder en la defensa qué consulta ejecuta realmente cada endpoint.

**CORS configurado desde el inicio.** El front-end de la Etapa 2 se sirve desde otro
origen; sin CORS el navegador bloquearía las llamadas. Configurarlo ahora evita
descubrirlo en la integración.

**Swagger en `/docs`.** Más corto de tipear que la ruta por defecto y más claro al
demostrar.

### Verificación

| Comprobación | Resultado |
|---|---|
| `mvn compile` | Éxito |
| Esquema cargado en MySQL 8.0.46 | 14 tablas |
| Columna `disponible` en `PRODUCTO` | `tinyint(1) NOT NULL DEFAULT 1` |
| Arranque de la aplicación | `Started AlmacenApplication in 4.567 seconds` |
| Pool de conexiones a MySQL | `HikariPool-1 - Start completed` |
| Servidor HTTP | `Tomcat started on port 8080` |
| `GET /v3/api-docs` | 200, OpenAPI 3.1.0 |
| `GET /docs` | 302 → Swagger UI, 200 |
| `GET /noexiste` | 404 con cuerpo JSON |
| Esquema después de arrancar | 14 tablas, sin cambios — `ddl-auto=none` confirmado |

El documento OpenAPI sale con `"paths": {}` porque todavía no hay ningún
`@RestController`. Es lo esperado en este paso.

---

## Paso 1 — Entidades sin dependencias

### Qué se hizo

Las cuatro entidades que no tienen ninguna clave foránea: `Rol`, `Categoria`,
`Proveedor` y `MedioPago`. Corresponden al bloque 1 de `schema_almacen.sql`.

Van primero porque todo lo demás las referencia: `Usuario` necesita `Rol`,
`Producto` necesita `Categoria`, `Pedido` necesita `MedioPago` y tanto
`ProductoProveedor` como `PedidoProveedor` necesitan `Proveedor`.

### Archivos creados

| Clase | Tabla | Responsabilidad |
|---|---|---|
| `model/Rol.java` | `ROL` | Rol del usuario: Cliente o Administrador (`CONTEXTO_NEGOCIO.md` §2) |
| `model/Categoria.java` | `CATEGORIA` | Agrupa productos para filtrar el catálogo (`CONTEXTO_NEGOCIO.md` §3.2) |
| `model/Proveedor.java` | `PROVEEDOR` | Quien abastece al almacén (`CONTEXTO_NEGOCIO.md` §4) |
| `model/MedioPago.java` | `MEDIOPAGO` | Medio con el que se abona un pedido (`CONTEXTO_NEGOCIO.md` §3.5) |

### Archivo modificado

`application.properties` — se agregó la estrategia de nombres físicos. Ver
Decisiones transversales.

### Anotaciones utilizadas

| Anotación | Qué hace |
|---|---|
| `@Entity` | Marca la clase como persistente. Hibernate la registra en el contexto y la incluye en la validación de esquema |
| `@Table(name = "...")` | Vincula la clase con su tabla. Necesario porque las tablas están en mayúsculas y la clase no |
| `@Id` | Declara la clave primaria |
| `@GeneratedValue(strategy = IDENTITY)` | El valor lo genera la base con `AUTO_INCREMENT`. Hibernate lo lee después del `INSERT`, no lo calcula |
| `@Column(name, nullable, length)` | Mapea el atributo a su columna y replica en el código las restricciones que ya tiene el esquema |

Sobre `IDENTITY` frente a las otras estrategias: `AUTO` dejaría que Hibernate
elija, y en MySQL suele terminar usando una tabla de secuencias que este esquema
no tiene. `IDENTITY` es la que se corresponde con el `AUTO_INCREMENT` del script.

El tipo de la clave es `Integer` y no `int` para que una entidad todavía no
persistida tenga el id en `null` en vez de en `0`, que es un valor válido
indistinguible de "sin asignar". Además `JpaRepository<Rol, Integer>`
(`DISEÑO.md` §5.1) necesita un tipo objeto.

`telefono` se mapea como texto y no como número: puede llevar prefijo, guiones o
un cero inicial que un entero perdería, y nunca se opera aritméticamente con él.

### Verificación

Se ejecutó la aplicación con `spring.jpa.hibernate.ddl-auto=validate`, que hace
que Hibernate compare cada entidad contra su tabla real y falle si algo no
coincide.

| Intento | Resultado |
|---|---|
| Con la estrategia de nombres por defecto | ❌ `Schema-validation: missing table [categoria]` |
| Con `PhysicalNamingStrategyStandardImpl` | ✅ `Started AlmacenApplication in 5.283 seconds` |

El segundo arranque significa que las cuatro entidades, sus ocho columnas y sus
cuatro claves primarias coinciden exactamente con el esquema.

La validación se corrió pasando la propiedad por línea de comandos, sin tocar el
archivo: `application.properties` sigue en `ddl-auto=none`. El esquema quedó en
14 tablas, sin cambios.

---

## Paso 2 — Entidades con dependencias

### Qué se hizo

Las diez entidades restantes, las que tienen claves foráneas. Con esto el modelo
queda completo: catorce entidades para las catorce tablas del esquema.

### Archivos creados

| Clase | Tabla | Rol en el dominio |
|---|---|---|
| `Usuario` | `USUARIO` | Persona registrada; su `Rol` define qué puede hacer |
| `Producto` | `PRODUCTO` | Entidad central: catálogo, carrito, stock |
| `ProductoProveedor` | `PRODUCTOXPROVEEDOR` | Clase asociativa N:N con atributo propio |
| `Carrito` | `CARRITO` | Carrito transitorio y reutilizable del usuario |
| `DetalleCarrito` | `DETALLECARRITO` | Línea del carrito; no congela precio |
| `Pedido` | `PEDIDO` | Comprobante de compra; no se edita ni se borra |
| `DetallePedido` | `DETALLEPEDIDO` | Línea del comprobante; **sí** congela precio |
| `PedidoProveedor` | `PEDIDOPROVEEDOR` | Orden de compra; su paso a "recibido" repone stock |
| `DetallePedidoProveedor` | `DETALLEPEDIDOPROVEEDOR` | Línea de la orden de compra |
| `MovimientoStock` | `MOVIMIENTOSTOCK` | Auditoría de toda entrada y salida |

### Decisiones de mapeo

**Todos los `@ManyToOne` en `FetchType.LAZY`.** El valor por defecto de
`@ManyToOne` es `EAGER`: cargar un pedido traería en la misma consulta su
usuario, su medio de pago, y por cada línea el producto y la categoría del
producto. Con `LAZY` cada relación se carga solo si alguien la pide. Es la
diferencia entre una consulta y quince.

**Las tres composiciones con `cascade = ALL` y `orphanRemoval = true`.** El
rombo negro de `DISEÑO.md` §3 significa que el hijo no existe sin el padre, y
eso se traduce en esas dos opciones: `cascade` propaga el guardado y el borrado,
`orphanRemoval` borra de la base la línea que se saca de la colección. Sin lo
segundo quedaría una fila huérfana apuntando a un padre que ya no la referencia.

**Métodos `agregarDetalle` en los tres padres.** En una relación bidireccional,
hacer solo `detalles.add(linea)` deja la línea sin padre asignado y el `INSERT`
falla por la clave foránea. El método toca los dos extremos a la vez, para que
sea imposible dejarlos desincronizados.

**`BigDecimal` para todo lo monetario.** Las columnas son `DECIMAL(10,2)`. El
punto flotante binario no representa exactamente los decimales — `0.1 + 0.2` no
da `0.3` — y con plata ese error se acumula. Se mapean con `precision = 10` y
`scale = 2`.

**`LocalDateTime` con valor asignado en Java.** Las columnas `fecha` tienen
`DEFAULT CURRENT_TIMESTAMP`, pero ese default solo actúa si la columna no
aparece en el `INSERT`, y Hibernate siempre la incluye. Si no se asignara en
Java, intentaría insertar `NULL` en una columna `NOT NULL`.

**`precioUnitario` en `DetallePedido` y no en `DetalleCarrito`.** Es la
traducción directa de la regla de precio congelado
(`CONTEXTO_NEGOCIO.md` §6). El carrito todavía no es una compra: si cambia un
precio, debe reflejarlo. El pedido es un comprobante: tiene que poder
reimprimirse idéntico meses después.

**`ProductoProveedor` como entidad y no como `@ManyToMany`.** La relación tiene
un atributo propio, `precioCompra`, que no pertenece al producto ni al proveedor
sino al vínculo: el mismo producto cuesta distinto según quién lo provea. Una
tabla intermedia generada por el ORM no puede llevar columnas extra.

### Verificación

Se ejecutó con `ddl-auto=validate`, que compara cada entidad, cada columna y
cada clave foránea contra el esquema real y falla ante cualquier discrepancia.

| Comprobación | Resultado |
|---|---|
| `./mvnw compile` | Éxito |
| `validate` con las 14 entidades | ✅ `Started AlmacenApplication in 7.23 seconds` |
| Esquema después de validar | 14 tablas, sin cambios |
| `application.properties` | Sigue en `ddl-auto=none` |

Arrancar con `validate` significa que las catorce entidades, sus columnas, sus
tipos y sus catorce claves foráneas coinciden con el esquema.

---

## Paso 3 — Repositories

### Qué se hizo

Las catorce interfaces de acceso a datos, una por entidad como define
`DISEÑO.md` §5.1, más un `package-info.java` que documenta el patrón.

### El patrón Repository

Cada interfaz extiende `JpaRepository<Entidad, Integer>` y con eso hereda el
CRUD completo sin escribir una línea: `save`, `findById`, `findAll`,
`deleteById`, `count`, `existsById`, más paginación y ordenamiento.

**No hay ninguna clase `XxxDAOImpl`.** El DAO clásico es una interfaz con su
implementación escrita a mano, armando `PreparedStatement` y recorriendo un
`ResultSet`. Repository es cómo Spring Data JPA resuelve el mismo problema
apoyándose en el ORM: la implementación la genera Spring en tiempo de ejecución,
por proxy, a partir de la interfaz (`DISEÑO.md` §1).

### Query methods

Spring Data deriva el SQL del **nombre** del método:

| Método | Se traduce en |
|---|---|
| `findByDisponibleTrue()` | `WHERE disponible = true` |
| `findByEmail(String)` | `WHERE email = ?` |
| `existsByEmail(String)` | `SELECT COUNT(*) > 0 WHERE email = ?` |
| `findByCategoria_IdCategoria(Integer)` | `JOIN CATEGORIA ... WHERE idCategoria = ?` |
| `findByStockActualLessThanEqualOrderByStockActualAsc(Integer)` | `WHERE stockActual <= ? ORDER BY stockActual ASC` |

El guion bajo navega la relación: de `Producto` a `Categoria`, y de ahí a su
clave. Se traduce en un JOIN.

### Por qué existe esta capa

Los Services dependen de estas interfaces, no de una implementación concreta con
SQL adentro. Es la inversión de dependencias: si cambiara el motor de base de
datos, lo que cambia es el dialecto en la configuración, no la lógica de
negocio. Sin esta capa, cada Service tendría consultas mezcladas con reglas de
negocio y no se podría razonar sobre ninguna de las dos por separado.

### Repositories fuera de alcance

`ProductoProveedorRepository`, `PedidoProveedorRepository` y
`DetallePedidoProveedorRepository` no los usa ningún Service de esta entrega.
Existen porque `DISEÑO.md` §5.1 define un repository por entidad y porque la
Etapa 2 los va a necesitar. Están marcados como tales en su Javadoc.

### Verificación

Spring Data traduce los nombres de método a SQL **al levantar el contexto**, no
al invocarlos. Un nombre mal escrito, o que referencie una propiedad
inexistente, impide que la aplicación arranque con un `PropertyReferenceException`.

| Comprobación | Resultado |
|---|---|
| `./mvnw compile` | Éxito |
| Arranque de la aplicación | ✅ `Started AlmacenApplication in 5.816 seconds` |
| Detección de Spring Data | ✅ `Found 14 JPA repository interfaces` |
| Derivación de los query methods | ✅ Sin `PropertyReferenceException` |
| Validación de esquema | ✅ Sigue pasando con las 14 entidades |

Que arranque prueba dos cosas: que los catorce repositories se instanciaron como
beans, y que los nombres de todos los métodos de consulta se pudieron traducir
contra el modelo. La ejecución real de las consultas contra datos se ejercita en
el Paso 6, con los primeros endpoints.

---

## Paso 4 — DTOs

### Qué se hizo

Los seis DTO de salida que lista `DISEÑO.md` §5.2, ocho DTO de entrada con las
validaciones, y un test que verifica el mapeo y las validaciones.

### Salida — `dto/`

| DTO | Contenido |
|---|---|
| `UsuarioDTO` | Datos públicos. **Sin contraseña.** Rol aplanado a su tipo |
| `ProductoDTO` | Producto con la categoría aplanada en `idCategoria` + `nombreCategoria` |
| `DetalleCarritoDTO` | Línea del carrito, con `precioActual` y `stockDisponible` |
| `CarritoDTO` | Carrito con sus líneas, `cantidadItems` y `sumaTotal` |
| `DetallePedidoDTO` | Línea del comprobante, con `precioUnitario` congelado |
| `PedidoDTO` | Comprobante completo con sus líneas |

### Entrada — `dto/request/`

`LoginRequest`, `UsuarioRegistroRequest`, `ProductoRequest`, `CategoriaRequest`,
`ProveedorRequest`, `AgregarAlCarritoRequest`, `ActualizarCantidadRequest`,
`ConfirmarPedidoRequest`.

Están separados de los de salida a propósito. Lo que entra no tiene id, puede
venir incompleto y hay que desconfiar; lo que sale ya pasó por el Service y está
persistido. Una sola clase para ambos usos obliga a dejar campos opcionales "por
si acaso" y permite que un cliente mande un id que no le corresponde tocar.

`UsuarioRegistroRequest` no tiene campo `rol`: el registro público siempre crea
un Cliente (`CONTEXTO_NEGOCIO.md` §2). Si el rol viajara en el cuerpo de la
petición, cualquiera podría darse de alta como Administrador.

### `precioActual` contra `precioUnitario`

Los dos DTO de línea nombran distinto el precio, y la diferencia no es cosmética:

- `DetalleCarritoDTO.precioActual` sale de `producto.precio`. El carrito no
  congela nada: si el almacén cambia un precio, el carrito lo refleja.
- `DetallePedidoDTO.precioUnitario` sale de la columna de `DetallePedido`. Es lo
  que el cliente pagó, y no cambia aunque el producto suba después
  (`CONTEXTO_NEGOCIO.md` §6).

Nombrarlos igual invitaría a confundirlos justo donde la regla importa.

### Por qué son records

Las entidades tienen que ser clases mutables con constructor sin argumentos:
Hibernate las instancia por reflexión y las va poblando. Un DTO es lo contrario
— se construye una vez, ya completo, y nadie debería poder modificarlo después.
El `record` da campos finales, constructor canónico, `equals`, `hashCode` y
`toString` generados, y ningún setter.

### Validación de forma contra reglas de negocio

Las anotaciones validan la **forma** del dato: que el email parezca un email,
que la cantidad sea al menos 1, que el precio entre en `DECIMAL(10,2)`. Los
límites de `@Size` replican los del esquema, para convertir un error ilegible
del driver de MySQL en un mensaje que dice qué campo está mal y por qué.

Las reglas de **negocio** —que haya stock, que el email no esté tomado, que el
carrito no esté vacío— son otra cosa: necesitan consultar el estado del sistema
y viven en los Services.

### Verificación

`src/test/java/com/tpo/almacen/dto/DtoTest.java` — siete tests, sin contexto de
Spring ni base de datos: arma los objetos en memoria y verifica el mapeo.

| Test | Qué prueba |
|---|---|
| `usuarioDtoOcultaLaContrasena` | El hash no aparece por ningún camino |
| `productoDtoAplanaLaCategoria` | Id y nombre de categoría en campos planos |
| `carritoDtoSumaItems` | `cantidadItems` suma cantidades, no líneas |
| `detallePedidoUsaElPrecioCongelado` | Producto a 5000 comprado a 3500 → el DTO muestra **3500** |
| `pedidoDtoComponeLineas` | Líneas, medio de pago y nombre de usuario |
| `validacionRechazaCantidadCero` | `@Min(1)` funciona sobre un record |
| `validacionRechazaRegistroInvalido` | Email mal formado y contraseña corta dan 2 errores |

```
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

El cuarto es el que más importa: prueba con datos concretos que la regla de
precio congelado se cumple. Y los dos últimos confirman que Bean Validation
funciona sobre records, que no es obvio: la validación de records recién existe
desde Jakarta Validation 3 y Hibernate Validator 8.

---

## Paso 5 — Manejo de errores

### Qué se hizo

El paquete `exception/`: tres excepciones propias, un formato único de respuesta
de error, un `@RestControllerAdvice` que traduce todo a HTTP, y un test que
verifica cada traducción con peticiones reales.

### Archivos creados

| Archivo | Responsabilidad |
|---|---|
| `RecursoNoEncontradoException` | Se pidió algo que no existe → 404 |
| `ReglaNegocioException` | Choca con el estado del sistema → 409 |
| `StockInsuficienteException` | Caso particular de la anterior, con los números desglosados |
| `ErrorResponse` | Cuerpo único de todas las respuestas de error |
| `ManejadorGlobalErrores` | El `@RestControllerAdvice` |
| `package-info.java` | Documentación del enfoque |

### Las excepciones no saben que existe HTTP

`RecursoNoEncontradoException` no menciona `404` ni conoce `HttpStatus`. Dice
que un recurso no existe, y nada más. La traducción a código de estado la hace
el advice, que es el único lugar del proyecto donde una regla de negocio se
convierte en una respuesta HTTP.

Esto importa por dos razones. Una de diseño: el Service es lógica de negocio y
no debería depender de la tecnología de transporte. Y una muy concreta de este
proyecto: hay **dos** capas de presentación. El menú de consola captura las
mismas excepciones y las traduce a un mensaje en pantalla. Si la excepción
cargara un `HttpStatus` adentro, la consola arrastraría un concepto que no le
sirve para nada.

### Ningún `try/catch` en los Controllers

El advice intercepta lo que suba desde cualquier `@RestController`. Los métodos
escriben el camino feliz y nada más. Sin él, cada Controller repetiría el mismo
bloque de captura y tarde o temprano dos endpoints responderían distinto ante el
mismo error.

### Los códigos, elegidos por lo que significan

| Código | Cuándo | Por qué ese y no otro |
|---|---|---|
| **400** | Falta un campo, el JSON está roto, un id no es número | El pedido está mal escrito; el cliente tiene que corregirlo |
| **404** | El recurso no existe | El pedido está bien, el recurso no está |
| **409** | Sin stock, email ya tomado, carrito vacío | El pedido está bien y el recurso existe, pero choca con el estado actual. Repetirlo más tarde podría funcionar — por eso no es un 400 |
| **500** | Cualquier otra cosa | El único que indica un defecto del servidor y no del pedido |

### Dos decisiones puntuales

**`StockInsuficienteException` guarda los números por separado**, no enterrados
en el texto. El advice los devuelve desglosados —`solicitado`, `disponible`,
`faltante`— para que el menú de consola arme su propio mensaje y un front-end
pueda ofrecer "llevar solo las 3 disponibles" sin parsear una cadena.

**El handler de 500 registra el stack trace en el log pero no lo devuelve.** Al
cliente le llega un mensaje genérico; los detalles internos quedan del lado del
servidor.

### Verificación

`src/test/java/com/tpo/almacen/exception/ManejadorGlobalErroresTest.java` —
siete tests con MockMvc en modo standalone: sin base de datos, sin contexto
completo, solo la cadena Controller → advice → respuesta. Un controller de
prueba, definido dentro del test, lanza cada excepción.

| Test | Qué prueba |
|---|---|
| `devuelve404` | Status, cuerpo completo, y que `errores` **no aparezca** cuando no hay errores de campo |
| `devuelve409` | Regla de negocio → Conflict |
| `stockInsuficienteDesglosado` | Solicitado 10, disponible 3 → `faltante: 7` en el cuerpo |
| `validacionDevuelve400ConCampos` | `{"idProducto": null, "cantidad": 0}` → los dos mensajes, por campo |
| `jsonRotoDevuelve400` | JSON malformado da 400 y no 500 |
| `tipoEquivocadoDevuelve400` | `/numero/abc` → "El parámetro 'id' debe ser de tipo Integer" |
| `errorInesperadoNoFiltraDetalles` | 500 genérico, y se verifica que el texto interno **no** esté en la respuesta |

```
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Durante la corrida aparece un `ERROR` en el log con el stack trace de
`/prueba/explota`. Es el comportamiento correcto: el handler de 500 registra el
detalle del lado del servidor mientras devuelve el mensaje genérico.

---

## Paso 6 — CRUD de Categoria y Proveedor

### Qué se hizo

El primer corte vertical completo del sistema: Service y Controller de dos
entidades, con tests de integración contra la base real.

| Archivo | Capa |
|---|---|
| `service/CategoriaService`, `service/ProveedorService` | Lógica de negocio |
| `controller/CategoriaController`, `controller/ProveedorController` | Comunicación HTTP |
| `service/package-info`, `controller/package-info` | Documentación de cada capa |

Modificados: `Proveedor` (columna `activo`), `ProveedorRepository` (consultas que
respetan la baja lógica), `ProductoRepository` (`existsByCategoria_IdCategoria`),
`pom.xml` (plugin Failsafe).

### Endpoints

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/categorias` | 200 |
| GET | `/categorias/{id}` | 200 / 404 |
| POST | `/categorias` | 201 + `Location` / 400 / 409 |
| PUT | `/categorias/{id}` | 200 / 404 / 409 |
| DELETE | `/categorias/{id}` | 204 / 404 / 409 si tiene productos |
| GET | `/proveedores?incluirInactivos=` | 200 |
| GET | `/proveedores/buscar?nombre=` | 200 |
| GET | `/proveedores/{id}` | 200 / 404 |
| POST | `/proveedores` | 201 + `Location` / 400 / 409 |
| PUT | `/proveedores/{id}` | 200 / 404 / 409 |
| DELETE | `/proveedores/{id}` | 204 — baja lógica |
| PATCH | `/proveedores/{id}/activar` | 200 / 409 si ya está activo |

Las rutas no llevan prefijo `/api` porque `CONTEXTO_NEGOCIO.md` §2 nombra el
registro como `POST /usuarios`, y conviene que el resto siga esa forma.

### Reparto de responsabilidades

El Controller hace tres cosas: recibe la petición, delega en el Service, arma la
respuesta con su código. No valida reglas, no toca repositories, no tiene
`try/catch`.

El Service tiene las reglas y no sabe que existe HTTP: lanza
`RecursoNoEncontradoException` o `ReglaNegocioException` sin decidir qué código
corresponde. Es lo que permite que el menú de consola use el mismo Service.

### Inyección por constructor

Las dependencias son `final` y se reciben en el constructor, no por campo con
`@Autowired`. Así no pueden cambiar después de construido el objeto, es
imposible instanciar el Service sin ellas, y en un test se le pueden pasar dobles
de prueba sin levantar Spring.

### POST contra PUT

La diferencia no es de forma sino de efecto: POST dos veces crea dos recursos,
PUT dos veces con el mismo cuerpo deja el mismo resultado. Por eso el alta es
POST y la modificación es PUT. La reactivación de un proveedor es PATCH: cambia
un solo aspecto del recurso, no lo reemplaza.

El 201 incluye la cabecera `Location` con la URL del recurso nuevo, para que el
cliente no tenga que armarla concatenando el id.

### Borrado: uno físico y uno lógico

**Categoria: físico**, pero rechazado con 409 si tiene productos asignados. La
clave foránea lo impediría igual; preguntando antes se responde un mensaje que
explica el problema en vez de dejar subir el error del driver.

**Proveedor: lógico.** Apaga `activo`. Un proveedor puede tener órdenes de compra
históricas que lo referencian. Se devuelve 204 igual que en un borrado físico:
desde afuera el recurso dejó de estar en el listado, y cómo se implementa por
dentro no es asunto del cliente.

Dar de baja algo que ya está dado de baja se rechaza en vez de no hacer nada. En
una operación de administración, un mensaje explícito evita creer que se actuó
sobre el proveedor equivocado.

Y al intentar crear un proveedor cuyo nombre existe pero está inactivo, el
mensaje indica reactivarlo. Crear un duplicado partiría el historial en dos.

### Separación de tests: Surefire y Failsafe

| Comando | Qué corre | Necesita MySQL |
|---|---|---|
| `./mvnw test` | `*Test` — unitarios | No |
| `./mvnw verify` | `*Test` + `*IT` | Sí |

Los de integración levantan el contexto completo y pegan contra la base real.
`@Transactional` en la clase de test hace que cada uno se revierta al terminar.

### Verificación

```
Tests run: 14, Failures: 0, Errors: 0   (unitarios)
Tests run: 10, Failures: 0, Errors: 0   (integración)
BUILD SUCCESS
```

Los diez de integración cubren lo que la consigna pide demostrar: GET, POST,
PUT, DELETE, casos exitosos y casos con datos inválidos o recursos inexistentes.
El más completo, `cicloCompletoDeProveedor`, recorre alta → consulta →
modificación → baja → comprobar que desaparece del listado → comprobar que
aparece con `incluirInactivos=true` → reactivación, en una sola secuencia.

Comprobaciones adicionales con el servidor levantado:

- `/v3/api-docs` publica las 12 operaciones (antes venía con `paths: {}`).
- `POST /proveedores` válido → 201 con el cuerpo del recurso creado.
- `POST /proveedores` con campos vacíos → 400 con los tres campos detallados.
- La base quedó en cero filas: los tests revirtieron y la prueba manual se limpió.

---

## Paso 7 — Usuario y login

### Qué se hizo

Registro, autenticación y consulta de usuarios, más la carga de los datos de
referencia que el sistema necesita para operar.

| Archivo | Responsabilidad |
|---|---|
| `service/UsuarioService` | Registro, autenticación, consulta |
| `controller/UsuarioController` | `POST /usuarios`, `GET /usuarios`, `GET /usuarios/{id}` |
| `controller/AuthController` | `POST /auth/login` |
| `exception/CredencialesInvalidasException` | Credenciales que no coinciden → 401 |
| `config/CargaInicial` | Siembra roles y medio de pago predeterminado |

### Datos de referencia contra datos de demostración

`CargaInicial` es un `CommandLineRunner` que garantiza lo que el código necesita
para funcionar: los dos roles de `CONTEXTO_NEGOCIO.md` §2 y el medio de pago
predeterminado. Sin el rol Cliente no se puede registrar a nadie, porque
`USUARIO.idRol` es `NOT NULL`; lo mismo vale para `PEDIDO.idMedioPago`.

Es idempotente: solo inserta lo que falta. Arrancar cien veces no duplica nada.

Se hace por código y no con `INSERT` en `schema_almacen.sql` por dos razones: el
script sigue siendo solo estructura, y el código que depende de estos valores los
busca **por nombre y no por id**, así que no importa qué número les toque.

Los datos de demostración —categorías, productos, usuarios de ejemplo— son otra
cosa y van en el Paso 11.

### El rol lo fija el servidor

`UsuarioRegistroRequest` no tiene campo `rol`. El registro público siempre crea
un Cliente. Si el rol viajara en el cuerpo de la petición, cualquiera podría
darse de alta como Administrador mandando un JSON.

### BCrypt

La contraseña se hashea antes de guardarse. `matches()` vuelve a hashear lo
recibido usando la sal almacenada y compara los resultados: el hash guardado
nunca se descifra, porque BCrypt no es reversible.

### Los dos fallos de login son indistinguibles

Email inexistente y contraseña incorrecta lanzan la **misma** excepción con el
**mismo** mensaje. Si difirieran, cualquiera podría averiguar qué direcciones
están registradas probando emails y mirando cuál de los dos errores vuelve.

### Por qué 401 y no 403

401 Unauthorized es "no sé quién sos". 403 Forbidden sería "sé quién sos, pero no
podés hacer esto". Acá el problema es de identidad, no de permisos.

### Por qué el login es POST si solo consulta

Las credenciales viajan en el cuerpo. Con GET irían en la URL, y terminarían en
el historial del navegador y en los logs de acceso del servidor.

### Por qué `AuthController` está separado

Autenticar no es una operación sobre el recurso "usuario": no lo crea, no lo
consulta ni lo modifica. Meterlo en `UsuarioController` haría que `/usuarios`
signifique dos cosas distintas.

### Verificación

```
Tests run: 14, Failures: 0, Errors: 0   (unitarios)
Tests run: 19, Failures: 0, Errors: 0   (integración)
BUILD SUCCESS
```

Nueve tests nuevos en `UsuarioYLoginIT`:

| Test | Qué prueba |
|---|---|
| `registraClientePorDefecto` | 201, `Location`, rol `Cliente` asignado por el servidor |
| `laRespuestaNoTraeLaContrasena` | Ni el campo, ni la clave en claro, ni el hash |
| `laContrasenaSeGuardaHasheada` | Lo guardado empieza con `$2a$` y mide 60 caracteres |
| `rechazaEmailDuplicado` | 409 |
| `rechazaEmailMalFormado` | 400 con el campo detallado |
| `loginCorrecto` | 200 con el `UsuarioDTO` |
| `losDosFallosDanElMismoError` | Compara los dos cuerpos y exige que sean iguales |
| `elListadoNoExponeContrasenas` | `GET /usuarios` limpio |
| `usuarioInexistente` | 404 |

Comprobaciones con el servidor levantado:

- `ROL` quedó con `Cliente` y `Administrador`; `MEDIOPAGO` con `Transferencia`.
- Arrancar de nuevo dejó los roles en 2: la carga es idempotente.
- Registro → 201 con el DTO, sin contraseña.
- Login correcto → 200. Login con clave equivocada → 401 "Email o contrasena
  incorrectos".
- Lo guardado en la columna fue
  `$2a$10$msZxoC4JsE2m.7H.aR8JkO/p6GiE0F1X6nSFpIRTcFhS7M1.m960i`, no la
  contraseña.

---

## Paso 8 — Producto: ABM, catálogo y stock

### Qué se hizo

`ProductoService` y `ProductoController`. Cubre tres casos de uso de la entrega:
ver productos, agregar/modificar/sacar productos, y visualizar stock.

### Endpoints

| Método | Ruta | Para quién |
|---|---|---|
| GET | `/productos?idCategoria=` | Cliente — solo disponibles |
| GET | `/productos/todos` | Admin — incluidos los dados de baja |
| GET | `/productos/buscar?nombre=` | Búsqueda parcial |
| GET | `/productos/stock?umbral=5` | Admin — stock bajo o agotado |
| GET | `/productos/{id}` | |
| POST | `/productos` | 201 + `Location` |
| PUT | `/productos/{id}` | El `stockActual` del cuerpo se ignora |
| DELETE | `/productos/{id}` | 204 — baja lógica |
| PATCH | `/productos/{id}/activar` | 409 si no tiene stock |

### Catálogo y vista de admin son dos rutas, no un flag

El cliente ve `/productos`; el administrador, `/productos/todos`. Podrían ser un
query param, pero son dos vistas con propósito distinto y el cliente no debería
poder pedir la del administrador cambiando un parámetro en la URL.

En `Proveedor` sí se usó un flag (`incluirInactivos`) porque ahí **las dos vistas
son del administrador**: no hay un consumidor externo del que separarlas.

### Las tres reglas de `DISEÑO.md` §4

**1. El stock no se edita por endpoint.** `ProductoRequest` trae `stockActual`
porque el mismo record sirve para el alta, pero el `PUT` lo descarta. Si se
pudiera editar a mano, el número y los `MovimientoStock` contarían historias
distintas y la auditoría dejaría de servir. Hay un test que manda `9999` y
verifica que el stock siga en `7`.

**2. La baja es lógica.** Los `DetallePedido` de comprobantes ya emitidos apuntan
al producto: borrarlo los dejaría huérfanos, y un comprobante tiene que poder
reimprimirse años después.

**3. Al llegar a cero, deja de estar disponible.** Implementado en
`descontarStock`.

### `descontarStock` vive en `ProductoService`

Lo va a invocar `PedidoService` al confirmar una compra, pero la regla vive acá.
Si la resta estuviera repartida entre los Services que necesitan tocar el stock,
habría que acordarse de aplicar en cada uno la condición "al llegar a cero se
despublica". Centralizándola, es imposible olvidarla.

Implementa dos reglas de `CONTEXTO_NEGOCIO.md`: §6, el stock nunca queda
negativo —se valida antes de restar—, y §5 Evento 2, al llegar a cero el producto
se marca como no disponible.

### Dos reglas propias

**Un producto creado con stock 0 nace no disponible.** No tendría sentido
publicarlo para que falle recién al confirmar la compra.

**No se puede reactivar un producto sin stock.** Mismo razonamiento: quedaría
visible en el catálogo y la compra fallaría. Cuando entre mercadería, vuelve
solo.

### Verificación

```
Tests run: 14, Failures: 0, Errors: 0   (unitarios)
Tests run: 35, Failures: 0, Errors: 0   (integración)
BUILD SUCCESS
```

Dieciséis tests nuevos en `ProductoIT`. Los que sostienen las reglas:

| Test | Qué prueba |
|---|---|
| `catalogoOcultaNoDisponibles` | Un producto dado de baja no aparece en el catálogo |
| `adminVeTodos` | Pero sí en `/productos/todos` |
| `actualizarIgnoraElStock` | Se manda `9999` en el `PUT`; el stock sigue en `7` |
| `bajaLogica` | Desaparece del catálogo **y la fila sigue existiendo** en la base |
| `productoSinStockNaceOculto` | Alta con stock 0 → `disponible: false` |
| `noSePublicaSinStock` | Reactivar sin stock → 409 |
| `alLlegarACeroSeDespublica` | Descontar 3 de 3 → stock 0 y `disponible: false` |
| `quedandoStockSigueDisponible` | Descontar 4 de 10 → stock 6, sigue publicado |
| `elStockNuncaQuedaNegativo` | Pedir 5 de 3 → excepción con `faltante: 2`, **y el stock queda en 3** |

El último verifica algo que se pasa por alto fácil: que al rechazar la operación
el stock no haya quedado a medio modificar.

---

## Paso 9 — Carrito

### Qué se hizo

`CarritoService` y `CarritoController`. Cubre tres casos de uso del cliente:
agregar al carrito, ver el total, y quitar o vaciar.

### Endpoints

| Método | Ruta | Qué hace |
|---|---|---|
| GET | `/carrito/{idUsuario}` | Carrito con líneas, `cantidadItems` y `sumaTotal` |
| POST | `/carrito/{idUsuario}/items` | Agrega producto, o **suma** si ya estaba |
| PUT | `/carrito/{idUsuario}/items/{idProducto}` | **Reemplaza** la cantidad |
| DELETE | `/carrito/{idUsuario}/items/{idProducto}` | Saca una línea |
| DELETE | `/carrito/{idUsuario}` | Vacía el carrito |

### El `idUsuario` en la ruta

Esta entrega no tiene sesión ni token. El login devuelve el `UsuarioDTO` y el
cliente se queda con el id, que después manda en cada llamada. Es una
consecuencia directa de haber dejado JWT para la Etapa 2: cuando exista sesión,
el id saldrá del token y desaparecerá de la URL.

La línea se identifica por el producto y no por su `idDetalleCarrito`, porque
desde afuera lo que importa es "el arroz que tengo en el carrito", no el número
interno de esa fila.

### POST suma, PUT reemplaza

Son dos operaciones distintas: "agregame 2 más" y "quiero 2 en total". Agregar
dos veces el mismo producto no crea una segunda línea — un carrito con el mismo
producto en dos renglones sería confuso y complicaría el total.

### El stock se controla sobre el acumulado

Agregar 3 y después 3 más de un producto con 5 unidades tiene que fallar, aunque
cada pedido por separado entre. La validación se hace sobre la cantidad que
quedaría en el carrito, no sobre la que se está agregando.

### El carrito no reserva stock

Agregar no descuenta nada (`CONTEXTO_NEGOCIO.md` §3.3). Se valida que haya stock
suficiente en ese momento para avisar temprano, pero es informativo: entre que
alguien agrega algo y confirma, otro cliente pudo llevarse las últimas unidades.
La validación que decide es la de `PedidoService` al confirmar.

Si el carrito reservara, dos personas mirando el mismo producto sin intención
real de comprar bloquearían mercadería.

### Una consulta no crea filas

`GET` sobre un usuario que nunca compró devuelve un carrito vacío **sin
persistirlo**. El carrito real se crea recién al agregar el primer producto. Un
`GET` que inserta una fila es un efecto secundario escondido en una lectura.

### El total se recalcula desde cero

Nunca se suma ni se resta sobre el valor anterior. Acumular haría que un error de
redondeo, una vez introducido, quedara pegado para siempre. Recalcular desde las
líneas mantiene el total siempre consistente con lo que el carrito contiene.

Es también el momento en que se toma el precio vigente del producto: el carrito
no congela precios, a diferencia del pedido.

### Vaciar conserva la entidad

Se limpian las líneas, no se borra el carrito (`CONTEXTO_NEGOCIO.md` §6). El
`orphanRemoval` de la composición borra las filas de `DETALLECARRITO`
automáticamente al sacarlas de la colección.

### Verificación

```
Tests run: 14, Failures: 0, Errors: 0   (unitarios)
Tests run: 49, Failures: 0, Errors: 0   (integración)
BUILD SUCCESS
```

Catorce tests nuevos en `CarritoIT`:

| Test | Qué prueba |
|---|---|
| `verNoCreaCarrito` | Consulta el repository y confirma que no hay fila |
| `agregarCreaElCarritoYCalculaTotal` | 2 × 3500 → subtotal y total en 7000 |
| `totalDeVariasLineas` | 2 × 3500 + 3 × 1200.50 = **10601.50** |
| `agregarDosVecesSumaCantidad` | Una sola línea con cantidad 5 |
| `elStockSeControlaSobreElAcumulado` | 3 + 3 sobre stock 5 → 409 con `solicitado: 6` |
| `agregarNoDescuentaStock` | Tras agregar 4, el stock sigue en 10 |
| `noSeAgregaUnProductoDadoDeBaja` | 409 |
| `cantidadCeroEsInvalida` | 400 |
| `actualizarCantidadReemplaza` | De 5 a 2 queda en **2**, no en 7 |
| `lineaInexistente` | 404 |
| `quitarLinea` | Queda una línea y el total se recalcula |
| `vaciarConservaElCarrito` | Total en 0 **y la entidad sigue en la base** |
| `unCarritoActivoPorUsuario` | Tras vaciar y volver a agregar, sigue habiendo uno solo |

Los dos que más importan son `agregarNoDescuentaStock`, que prueba con números
la regla de que el carrito no reserva, y `elStockSeControlaSobreElAcumulado`, que
cubre el caso que se escapa fácil: dos agregados que individualmente entran pero
juntos no.

---

## Paso 10 — Confirmación de pedido

### Qué se hizo

El núcleo del sistema: donde el carrito deja de ser una intención y se convierte
en un comprobante, el stock baja y queda registrado por qué.

| Archivo | Responsabilidad |
|---|---|
| `service/PedidoFactory` | Patrón Factory: arma el pedido desde el carrito |
| `service/PedidoService` | Confirmación transaccional e historial |
| `service/MovimientoStockService` | Auditoría de entradas y salidas |
| `dto/MovimientoStockDTO` | Movimiento para la API |
| `controller/PedidoController` | `/pedidos` |
| `controller/MovimientoStockController` | `/movimientos`, solo lectura |

### Endpoints

| Método | Ruta | |
|---|---|---|
| POST | `/pedidos/usuario/{idUsuario}` | Confirma el carrito → 201 + `Location` |
| GET | `/pedidos/usuario/{idUsuario}` | Historial del cliente |
| GET | `/pedidos/{idPedido}` · `/pedidos` | Consulta |
| GET | `/movimientos?tipo=` · `/movimientos/producto/{id}` | Auditoría |

**No hay PUT ni DELETE de pedidos, ni POST para crear uno a mano.** Faltan a
propósito: el único camino a un pedido es confirmar un carrito (`DISEÑO.md` §4),
y un comprobante no se edita ni se borra (`CONTEXTO_NEGOCIO.md` §6).

### El patrón Factory

Armar un pedido no es instanciar un objeto. Hay que recorrer cada línea del
carrito, crear su contraparte, **congelar el precio unitario** del producto en
ese instante, recalcular subtotales y sumar el total. Es lógica de creación no
trivial, y tenerla en su propia clase evita que `PedidoService` se convierta en
un método de cincuenta líneas.

La factory construye la **estructura**: líneas, precios y total. No decide el
`estado` ni valida stock — eso es política de negocio y queda en el Service. Así
la firma coincide con la de `DISEÑO.md` §5.4 y la clase tiene una sola
responsabilidad.

### Una sola transacción

La confirmación hace siete cosas: verificar el carrito, validar stock, armar el
pedido, marcarlo pagado, persistirlo, descontar stock con su movimiento, y vaciar
el carrito. Todo bajo un `@Transactional`.

No puede quedar un pedido creado con el stock sin descontar, ni el stock
descontado sin comprobante que lo justifique. O pasan las siete, o no pasa
ninguna.

### Por qué se valida todo antes de tocar nada

Podría parecer redundante: si el descuento falla, la transacción revierte igual.
Pero el recorrido previo cambia el mensaje de error. Sin él, un carrito con tres
productos donde falla el tercero habría descontado los dos primeros antes de
darse cuenta; aunque la base lo deshaga, el error reportado sería el de un estado
intermedio. Validando de entrada se puede decir exactamente qué producto falta y
cuánto.

Hay un test que lo comprueba: con dos productos donde el segundo no alcanza,
verifica que el stock del primero **siga intacto**.

### Un DTO que no está en `DISEÑO.md`

`MovimientoStockDTO`. La lista de `DISEÑO.md` §5.2 tiene seis y este no está,
pero es técnicamente necesario: `MovimientoStock` tiene una relación LAZY con
`Producto`, y con `open-in-view=false` devolver la entidad falla al serializarla.

Es exactamente el segundo motivo por el que existe el patrón. `Categoria` y
`Proveedor` sí se exponen como entidades porque no tienen relaciones que
resolver — la diferencia no es de criterio sino de necesidad.

### Bug encontrado por los tests

`DELETE /pedidos/{id}` devolvía **500 en lugar de 405**. El handler catch-all de
`Exception` se estaba tragando las excepciones propias de Spring MVC: cualquier
método no soportado o `Content-Type` incorrecto salía como error interno del
servidor, culpando al servidor de un error del cliente.

Se agregaron tres handlers: `HttpRequestMethodNotSupportedException` → 405 con la
cabecera de métodos permitidos, `HttpMediaTypeNotSupportedException` → 415, y
`NoResourceFoundException` → 404 para rutas inexistentes.

### Verificación

```
Tests run: 14, Failures: 0, Errors: 0   (unitarios)
Tests run: 64, Failures: 0, Errors: 0   (integración)
BUILD SUCCESS
```

Quince tests nuevos en `PedidoIT`. Los que sostienen las reglas:

| Test | Qué prueba |
|---|---|
| `confirmarGeneraElPedido` | 201, estado `pagado`, medio `Transferencia`, total 10601.50 |
| `confirmarDescuentaStock` | De 10 a 6 |
| `alAgotarseSeDespublica` | Stock 0, `disponible: false`, y fuera del catálogo |
| `confirmarRegistraMovimientos` | Un `salida` por línea, con el número de pedido |
| `confirmarVaciaElCarrito` | Vacío, y la entidad sigue existiendo |
| `elPrecioQuedaCongelado` | Se vende a 3500, se sube a 7000, el historial sigue diciendo **3500** |
| `stockQueSeFueEntreMedio` | Otro cliente se llevó unidades → 409 con `faltante: 5` |
| `elRechazoNoDejaRastro` | Sin pedido, sin movimientos, **sin tocar el stock del primer producto**, carrito intacto |
| `elComprobanteNoSeEditaNiSeBorra` | DELETE y PUT → 405 |

### El caso integrador, punta a punta

Verificado contra el servidor levantado:

1. Registro → usuario Cliente.
2. El admin crea categoría y un producto con **2 unidades**.
3. El cliente ve el catálogo: aparece.
4. Agrega las 2 al carrito → total 7000.00.
5. **El stock sigue en 2**: el carrito no reserva.
6. Confirma → 201, pedido `pagado`, `Transferencia`, total 7000.00.
7. **El stock queda en 0 y `disponible: false`.**
8. El catálogo queda vacío.
9. Queda el movimiento: `salida`, cantidad 2, "Venta - pedido #19".
10. El carrito quedó en 0 líneas y total 0.
11. Intentar volver a agregarlo → **409** "no esta disponible".
12. `DELETE /pedidos/1` → **405** con `Permitidos: [GET]`.
13. Ruta inexistente → **404** con el formato uniforme.

---

## Pasos 11 a 13 — Datos semilla, consola y documentación

### Paso 11 — Datos de demostración

`config/DatosDemo`, un `CommandLineRunner` con `@Profile("demo")`. Sin el perfil
no hace nada: la base queda con los datos de referencia de `CargaInicial` y nada
más.

Carga 2 usuarios, 5 categorías, 18 productos y 4 proveedores. El catálogo no es
arbitrario: incluye un producto con **una sola unidad** y otro **agotado**, y uno
de los proveedores está dado de baja. Son los tres casos que hacen falta para
mostrar en vivo el despublicado automático, el error de stock insuficiente y el
listado con y sin inactivos.

**Bug encontrado al probarlo:** `DatosDemo` corría *antes* que `CargaInicial` y
fallaba al no encontrar los roles. Un `CommandLineRunner` sin `@Order` queda en la
última prioridad, y yo solo se lo había puesto al segundo. Se resolvió con
`@Order(10)` en `CargaInicial`.

### Paso 12 — Menú de consola

Cuatro clases en `console/`, todas con `@Profile("consola")`:

| Clase | Responsabilidad |
|---|---|
| `MenuConsola` | Entrada, registro, login y derivación según el rol |
| `MenuCliente` | Catálogo, carrito, compra e historial |
| `MenuAdministrador` | Productos, stock, proveedores, categorías y auditoría |
| `ConsolaIO` | Lectura de teclado con reintento y salida con formato |

**Es el segundo cliente de la capa de servicios.** No se escribió ni una regla de
negocio nueva: las tres clases de menú llaman a los mismos Services que los
Controllers. Esa es la demostración más concreta de para qué sirve la división en
capas.

**El paralelo con el manejador de errores.** Los Services lanzan excepciones que
no saben que existe HTTP. En la API, `ManejadorGlobalErrores` las traduce a
códigos de estado; en la consola se traducen a un mensaje en pantalla. Es la misma
excepción resuelta de dos maneras, y solo es posible porque no lleva un
`HttpStatus` adentro.

**El servidor sigue levantado.** El menú bloquea el hilo principal esperando
teclado, pero Tomcat corre en sus propios hilos: se pueden usar el menú y Postman
al mismo tiempo, contra la misma base.

**`application-consola.properties`.** El menú comparte la salida estándar con el
log. Con la configuración por defecto, cada consulta de Hibernate se imprime en
medio del menú y lo vuelve ilegible. El perfil silencia todo lo que no sea del
proyecto.

### Paso 13 — Postman y documentación

`docs/changuito.postman_collection.json` — 9 carpetas, 58 peticiones. Se recorren
de arriba hacia abajo: cada carpeta guarda en variables de colección los ids que
la siguiente necesita. Varias peticiones traen tests automáticos que verifican no
solo el código sino el comportamiento, como que el `stockActual` enviado en un PUT
haya sido ignorado.

La carpeta **9. Casos de error** cubre lo que la consigna pide demostrar: un caso
por cada código, 400, 401, 404, 405 y 409.

`DEFENSA.md` — las preguntas de guía del PDF respondidas contra el código real,
más una sección de preguntas que un evaluador atento va a hacer y una tabla de
"si te piden modificar algo en vivo, buscá acá".

### Verificación de los tres pasos

Probado contra el servidor y la base reales:

| Comprobación | Resultado |
|---|---|
| Carga del perfil `demo` | 2 usuarios, 5 categorías, 18 productos, 4 proveedores |
| Catálogo | 17 publicados de 18: el agotado no aparece |
| Proveedores | 3 activos, 4 con inactivos |
| Segundo arranque | "Datos ya presentes", sigue en 18 productos |
| Login de los usuarios demo | 200 con rol correcto |
| Menú cliente | Login, catálogo, carrito, compra e historial, alimentado por stdin |
| Menú administrador | Stock, movimientos, proveedores, alta de categoría y producto, baja lógica |
| Persistencia de lo hecho por consola | Categoría y producto creados, producto 1 dado de baja |

En la corrida del menú cliente se compró el producto de una sola unidad. En la
corrida siguiente el catálogo mostró **16 productos en lugar de 17** y al intentar
agregarlo apareció `[ERROR] El producto 'Dulce de leche 400g' no esta disponible`:
la misma `ReglaNegocioException` que la API devuelve como 409, traducida a un
mensaje de pantalla. Es el ciclo completo funcionando en la segunda capa de
presentación, sin una línea de lógica duplicada.

---

## Ajustes sobre el menú de consola

Correcciones surgidas de probar la consola contra la base real.

### El bug de fondo: la consola se salteaba las validaciones

`MenuConsola.registrarse()` construía el `UsuarioRegistroRequest` y llamaba al
Service **directo**. Bean Validation solo se dispara con el `@Valid` de los
Controllers, así que las anotaciones nunca corrían: **la API rechazaba un email
sin arroba y la consola lo aceptaba.** Las mismas reglas aplicadas en un camino y
no en el otro.

La solución no fue duplicar las validaciones en la consola, sino inyectarle el
`Validator` de Jakarta y validar **contra las mismas anotaciones**:

```java
public String validar(Class<?> clase, String propiedad, Object valor) {
    var violaciones = validator.validateValue(clase, propiedad, valor);
    return violaciones.isEmpty() ? null : violaciones.iterator().next().getMessage();
}
```

Los DTO de `dto/request/` siguen siendo la única fuente de verdad, y las dos
capas de presentación las consultan. Agregar una regla ahí la hace valer en las
dos sin tocar ninguna.

### Reintento por campo

Antes, una contraseña corta cortaba con un `return` y devolvía al menú
principal: había que recomenzar el registro entero. Ahora cada dato se pide hasta
que cumple, y se reintenta **solo el campo que falló**. Escribiendo `0` se
abandona.

### Teléfono: exactamente 10 dígitos

`@Pattern(regexp = "\\d{10}")` en `UsuarioRegistroRequest` y `ProveedorRequest`.
Sin guiones, espacios ni prefijo. Al estar en el DTO, vale para la API y la
consola.

### Los errores ya no expulsan de la pantalla

El `try/catch` estaba solo en el bucle del menú principal. Una excepción lanzada
dentro del catálogo —agregar un producto dado de baja— subía hasta ahí y sacaba
al cliente de donde estaba navegando.

Ahora hay un método `ejecutar(Runnable)` que traduce las excepciones del dominio
a un mensaje, y lo usan las tres pantallas. Es el equivalente en consola de
`ManejadorGlobalErrores`: se muestra el error y se sigue donde se estaba.

### Navegación contextual

| Pantalla | Acciones disponibles sin volver al menú |
|---|---|
| Catálogo (completo o por categoría) | Agregar al carrito · Ir al carrito · Volver |
| Carrito | Cambiar cantidad · Quitar · Vaciar · Confirmar · Seguir comprando · Volver |

El catálogo se recarga en cada vuelta: si un producto se agota mientras se
navega, deja de aparecer.

### Confirmación antes de la dirección

Antes, elegir "confirmar compra" pedía la dirección de entrada, sin forma de
arrepentirse. Ahora muestra el carrito y pregunta **"¿Confirmar la compra por
$X?"**; la dirección se pide recién con un sí.

### El cliente no ve el stock

Se quitó la columna `STOCK` de las vistas del catálogo del cliente. Es
información de gestión, no de compra: al cliente le importa si puede llevar lo
que quiere, y de eso se entera al agregarlo o al confirmar.

Se aplicó **solo a la consola**. La API no se tocó: esta entrega se demuestra por
consola, y cambiar el contrato REST habría obligado a rehacer DTOs y tests sin
beneficio para lo que se entrega.

### Vista de stock del administrador

Se reemplazó el "mostrar productos con stock hasta N" —que obligaba a saber de
antemano qué se buscaba— por el listado de **todos** los productos ordenados por
stock, eligiendo si de menor a mayor o al revés. Cada fila se marca como
`AGOTADO`, `POCO STOCK` u `ok`.

### Sección ALERTAS

Nueva opción 6 del panel de administrador: productos con **menos de 5 unidades**,
separando los agotados —que ya no se venden— de los que están por agotarse, que
todavía están a tiempo. El umbral vive en `ProductoService.UMBRAL_ALERTA`, no
escrito a mano en la vista.

### Cierre de la entrada estándar

`Scanner.nextLine()` lanza `NoSuchElementException` al cerrarse la entrada
(Ctrl+D, o un guion de prueba que se queda sin líneas), y la aplicación terminaba
con un stack trace. Ahora se despide y sale limpio.

### Verificación

```
Tests run: 16, Failures: 0, Errors: 0   (unitarios)
Tests run: 64, Failures: 0, Errors: 0   (integración)
BUILD SUCCESS
```

Dos tests nuevos en `DtoTest` cubren las reglas de formato con casos concretos:

| Caso | Resultado |
|---|---|
| `1155550000` | válido |
| `115555000` · `11555500001` | rechazado por longitud |
| `11-5555-0000` · `11 5555 0000` · `+541155550000` | rechazado por formato |
| `11555500aa` | rechazado por letras |
| `ana.mail.com` · `ana@` · `@mail.com` · `hola` | email rechazado |

Y contra la consola real, alimentada por stdin:

- Registro con email sin arroba, teléfono con guiones y contraseña corta: **se
  reintenta cada campo por separado** y la cuenta se crea sin recomenzar.
- Agregar un producto dado de baja desde el catálogo: muestra el error y **vuelve
  al catálogo**, no al menú.
- Confirmar y responder que no: vuelve al carrito con todo intacto.
- ALERTAS: separa 1 agotado de 1 por agotarse.
- Stock ordenado ascendente: 18 productos, los dos críticos arriba.
- Alta de proveedor con teléfono `11-2233-4455`: rechazado, reintento, aceptado.

---

## Alineación con el material de APIs REST y Postman

La cátedra publicó un documento específico sobre endpoints y Postman que fija
cómo se evalúa la Etapa 1:

> *"El día de la defensa **NO se ejecutará ningún método main desde el IDE**.
> Deberán tener levantado su servidor de Spring Boot y demostrar todo el flujo
> del CRUD ejecutando **peticiones reales desde Postman en vivo**."*

Eso resuelve la duda que estaba abierta desde el Paso 2: la entrega se demuestra
por **API REST**, no por consola. El menú de consola se conserva porque es la
mejor evidencia de que la arquitectura por capas funciona —dos clientes sobre la
misma lógica— pero no es lo que se evalúa.

### Prefijo `/api`

Todos los controllers pasaron de `/productos` a `/api/productos`. El material usa
esa forma en cada ejemplo, incluido el código: `@RequestMapping("/api/productos")`.
Sin el prefijo, un docente que escriba la URL siguiendo su propio material
recibiría un 404.

Esto se aparta de `CONTEXTO_NEGOCIO.md` §2, que nombra el registro como
`POST /usuarios`. Se priorizó el material de evaluación sobre la nomenclatura del
documento de negocio; el recurso y su comportamiento son los mismos.

La documentación de la API sigue en `/docs` y `/v3/api-docs`, fuera del prefijo:
no son recursos del dominio.

### Environment de Postman

El material pide un Environment llamado `Local` con la variable `base_url`. Se
agregó `docs/Local.postman_environment.json` y la colección pasó de usar una
variable de colección `baseUrl` a `{{base_url}}`.

### Reordenamiento de la colección

El requisito es *"al menos 5 llamadas parametrizadas: GET de toda la lista, GET
por ID, POST, PUT y un DELETE completo"*. La colección ahora abre con la carpeta
**1. CRUD de Productos (los 5 verbos del TPO)**, que tiene exactamente esas cinco
encadenadas —el POST guarda el id que usan las tres siguientes— más una sexta que
demuestra que la baja fue lógica.

El DELETE físico quedó documentado aparte, en la carpeta de Categorías, con una
petición posterior que verifica el 404.

### Verificación contra el servidor

| Petición | Resultado |
|---|---|
| `GET /api/productos` | 200 |
| `POST /api/productos` | 201 + `Location: /api/productos/19` |
| `GET /api/productos/19` | 200 |
| `PUT /api/productos/19` con `stockActual: 99999` | 200, stock sigue en **10** |
| `DELETE /api/productos/19` | 204 |
| `GET /api/productos/19` después del DELETE | 200 con `disponible: false` |
| JSON sin una coma | **400** |
| `Content-Type: text/plain` | **415** |
| `GET /productos` (ruta vieja) | 404 — el prefijo es obligatorio |
| `GET /api/productos/abc` | 400 |
| `GET /api/productos/999999` | 404 |
| `DELETE /api/pedidos/1` | 405 |

Los 80 tests siguen en verde tras el cambio de rutas.
