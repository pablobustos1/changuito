# Almacén — Back-end (TPO Aplicaciones Interactivas, Etapa 1)

Back-end REST de un sistema de e-commerce para un almacén de barrio: catálogo,
carrito, pedidos, y un ciclo automático de stock que conecta la venta al cliente
con la reposición del proveedor.

| | |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 3.5.16 |
| Persistencia | Spring Data JPA / Hibernate sobre MySQL 8 |
| Build | Maven |
| Documentación de la API | springdoc-openapi (Swagger UI) |

## Documentos de referencia

| Archivo | Contenido |
|---|---|
| `DISEÑO.md` | Arquitectura, entidades, relaciones y los patrones de diseño previstos |
| `CONTEXTO_NEGOCIO.md` | Reglas de negocio, flujos de Cliente y Administrador, ciclo de eventos |
| `schema_almacen.sql` | Esquema MySQL completo — **la base se crea desde acá, no desde las entidades** |
| `DOCUMENTACION.md` | Bitácora de desarrollo y justificación de cada decisión |
| `DEFENSA.md` | Las preguntas de guía de la cátedra, respondidas contra el código |
| `ENDPOINTS.md` | Los 15 endpoints principales, con ejemplos y códigos de respuesta |
| `docs/Documentacion_Changuito.docx` | **Documento de entrega**, para subir al campus |
| `docs/changuito.postman_collection.json` | Colección de Postman: 62 peticiones |
| `docs/Local.postman_environment.json` | Environment `Local` con `base_url` |
| `docs/consigna-TPO.pdf` | Consigna y rúbrica de la cátedra |

De los cinco patrones previstos en `DISEÑO.md`, esta etapa implementa tres:
**Repository**, **DTO** y **Factory**. Strategy y Observer quedaron afuera porque
sus casos de uso —medios de pago y ciclo de reposición— no entraron en el alcance.
El razonamiento completo está en `DEFENSA.md`, sección de patrones de diseño.

## Requisitos

- JDK 21
- Maven 3.9+
- MySQL 8

## Puesta en marcha

**1. Crear la base de datos**

```bash
mysql -u root -p < schema_almacen.sql
```

El script crea la base `Almacen` y sus 14 tablas. Hibernate está configurado con
`ddl-auto=none`: **no crea ni modifica el esquema**, solo mapea contra el que ya existe.

**2. Levantar el servidor**

```bash
./mvnw spring-boot:run
```

Queda escuchando en `http://localhost:8080`.

## Perfiles

La aplicación tiene dos perfiles opcionales que se combinan como haga falta.

| Perfil | Qué hace |
|---|---|
| *(ninguno)* | Solo la API REST, con la base vacía |
| `demo` | Carga un almacén de ejemplo: 2 usuarios, 5 categorías, 18 productos, 4 proveedores |
| `consola` | Abre el menú de texto **además** de la API REST |

**Para la demostración, los dos juntos:**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo,consola
```

Con esa línea el menú queda en la terminal y la API sigue respondiendo en el
puerto 8080 al mismo tiempo, contra la misma base. Se pueden usar los dos a la
vez.

Usuarios que carga el perfil `demo`:

| Rol | Email | Contraseña |
|---|---|---|
| Cliente | `cliente@changuito.com` | `changuito123` |
| Administrador | `admin@changuito.com` | `changuito123` |

El catálogo de ejemplo incluye a propósito un producto con **una sola unidad** y
otro **agotado**, para poder mostrar en vivo el despublicado automático y el error
de stock insuficiente.

La carga es idempotente: arrancar de nuevo no duplica nada.

## Probar con Postman

Todos los endpoints cuelgan de **`/api`**, como usa el material de la cátedra:
`http://localhost:8080/api/productos`.

**Importar los dos archivos** (File → Import):

| Archivo | Qué es |
|---|---|
| `docs/changuito.postman_collection.json` | La colección, formato Collection v2.1 |
| `docs/Local.postman_environment.json` | El Environment `Local`, con `base_url = http://localhost:8080` |

Después de importar, seleccioná el environment **Local** arriba a la derecha.

**La carpeta 1 es la que pide la consigna**: los cinco verbos del CRUD sobre
Productos, encadenados, para correr de arriba hacia abajo sin tocar nada.

| # | Verbo | Endpoint |
|---|---|---|
| 1 | GET | `/api/productos` — lista completa |
| 2 | POST | `/api/productos` — crea, 201 + `Location` |
| 3 | GET | `/api/productos/{id}` — por id |
| 4 | PUT | `/api/productos/{id}` — actualiza |
| 5 | DELETE | `/api/productos/{id}` — 204 |

Las otras ocho carpetas cubren el resto del dominio. La última, **9. Casos de
error**, tiene un caso por cada código: 400, 401, 404, 405, 409 y 415.

### Sobre el DELETE

`Producto` y `Proveedor` usan **baja lógica**: la fila se conserva y se marca
como no disponible. Es una decisión de diseño de `DISEÑO.md` §4 — los
`DetallePedido` de comprobantes ya emitidos referencian al producto, y borrarlo
los dejaría huérfanos.

El **DELETE físico** está en `/api/categorias/{id}` (carpeta 3 de la colección),
que borra la fila y después devuelve 404.

## Configuración

Ningún parámetro de conexión está escrito en el código. Todos se leen de variables
de entorno con un valor por defecto pensado para localhost, así el servidor se puede
mover a otro equipo sin recompilar.

| Variable | Default | Descripción |
|---|---|---|
| `DB_HOST` | `localhost` | Host de MySQL |
| `DB_PORT` | `3306` | Puerto de MySQL |
| `DB_NAME` | `Almacen` | Nombre de la base |
| `DB_USER` | `root` | Usuario |
| `DB_PASSWORD` | `root` | Contraseña |
| `SERVER_PORT` | `8080` | Puerto del back-end |
| `CORS_ORIGINS` | `http://localhost:5500,...` | Orígenes habilitados para el front-end |
| `JWT_SECRET` | clave de desarrollo | Clave HMAC para firmar el token de sesión (≥32 caracteres) |
| `JWT_EXPIRACION_MINUTOS` | `120` | Vigencia del token de sesión |
| `MAIL_HOST` | `localhost` | Host SMTP para el mail de recuperación de contraseña |
| `MAIL_PORT` | `1025` | Puerto SMTP (`1025` es el de `npx maildev`, ver sección de tests) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | vacío | Credenciales SMTP, si el servidor las pide |
| `MAIL_SMTP_AUTH` / `MAIL_SMTP_STARTTLS` | `false` | Autenticación y TLS del SMTP |
| `FRONTEND_URL` | `http://localhost:5173` | Base del link que va dentro del mail de recuperación |

Ejemplo apuntando a otra máquina:

```bash
DB_HOST=192.168.0.20 DB_USER=almacen DB_PASSWORD=secreto mvn spring-boot:run
```

### Probar el mail de recuperación de contraseña sin un proveedor real

```bash
npx maildev
```

Levanta un SMTP falso en `localhost:1025` (el default de `MAIL_HOST`/`MAIL_PORT`,
no hace falta configurar nada más) con una bandeja web en http://localhost:1080
donde se puede ver el mail y copiar el link del token.

## Tests

```bash
./mvnw test      # unitarios: sin base de datos, andan en cualquier lado
./mvnw verify    # unitarios + integración: requieren MySQL andando
```

Los tests de integración (`*IT`) levantan el contexto completo y pegan contra la
base real. Corren dentro de una transacción que se revierte al terminar, así que
no dejan datos atrás.

## Si ya tenías la base creada

El esquema cambió dos veces desde la versión original. Si creaste la base antes,
en lugar de volver a correr el script alcanza con:

```sql
USE Almacen;
ALTER TABLE PRODUCTO  ADD COLUMN disponible BOOLEAN NOT NULL DEFAULT TRUE AFTER stockActual;
ALTER TABLE PROVEEDOR ADD COLUMN activo     BOOLEAN NOT NULL DEFAULT TRUE AFTER telefono;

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
```

Si preferís empezar de cero: `DROP DATABASE Almacen;` y volvé a ejecutar
`schema_almacen.sql`.

## Documentación de la API

Con el servidor levantado:

- **Swagger UI:** http://localhost:8080/docs
- **Especificación OpenAPI:** http://localhost:8080/v3/api-docs

Se genera sola a partir de los `@RestController`, así que se mantiene sincronizada
con el código.

## Estructura del proyecto

```
src/main/java/com/tpo/almacen/
├── AlmacenApplication.java   punto de entrada
├── config/                   CORS, OpenAPI, codificador de contraseñas
├── model/                    entidades @Entity
├── repository/               interfaces JpaRepository — patrón Repository
├── service/                  lógica de negocio
├── controller/               endpoints REST
├── dto/                      objetos de transferencia — patrón DTO
├── console/                  menú de texto — segunda capa de presentación
└── exception/                excepciones propias y manejador global
```

El flujo de una request es siempre el mismo y en un solo sentido:

```
HTTP → Controller → Service → Repository → MySQL
```

Todos los controllers publican bajo `/api`: `/api/productos`, `/api/categorias`,
`/api/carrito`, `/api/pedidos`, `/api/usuarios`, `/api/auth`, `/api/proveedores`
y `/api/movimientos`.

## Estado

Etapa 1 entregada: 36 endpoints REST, 14 entidades, 80 tests en verde. El avance
paso a paso está registrado en `DOCUMENTACION.md` y las preguntas de la defensa,
respondidas contra el código, en `DEFENSA.md`.

Entrega final (Etapa 2): sesión real con JWT, permisos por rol y por
propiedad del recurso, y recuperación de contraseña por mail — ver
`ENDPOINTS.md` para el detalle de cada endpoint nuevo (10.2, 11.2, 11.3) y
`security/`. 88 tests en verde (`./mvnw verify`).
