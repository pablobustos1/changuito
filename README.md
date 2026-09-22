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
| `DISEÑO.md` | Arquitectura, entidades, relaciones y los 5 patrones de diseño |
| `CONTEXTO_NEGOCIO.md` | Reglas de negocio, flujos de Cliente y Administrador, ciclo de eventos |
| `schema_almacen.sql` | Esquema MySQL completo — **la base se crea desde acá, no desde las entidades** |
| `DOCUMENTACION.md` | Bitácora de desarrollo y justificación de cada decisión |
| `docs/consigna-TPO.pdf` | Consigna y rúbrica de la cátedra |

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
mvn spring-boot:run
```

Queda escuchando en `http://localhost:8080`.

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

Ejemplo apuntando a otra máquina:

```bash
DB_HOST=192.168.0.20 DB_USER=almacen DB_PASSWORD=secreto mvn spring-boot:run
```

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
├── event/                    patrón Observer
├── payment/                  patrón Strategy
└── exception/                excepciones propias y manejador global
```

El flujo de una request es siempre el mismo y en un solo sentido:

```
HTTP → Controller → Service → Repository → MySQL
```

## Estado

Etapa 1 en desarrollo. El avance paso a paso está registrado en `DOCUMENTACION.md`.
