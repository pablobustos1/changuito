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
| 1 | Entidades sin dependencias | Pendiente |
| 2 | Entidades con dependencias | Pendiente |
| 3 | Repositories (patrón Repository) | Pendiente |
| 4 | DTOs (patrón DTO) | Pendiente |
| 5 | Manejo de errores y validación | Pendiente |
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
