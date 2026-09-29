const {
  Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType,
  Table, TableRow, TableCell, WidthType, ShadingType,
  PageBreak, LevelFormat, convertInchesToTwip, Footer, PageNumber,
} = require('docx');
const fs = require('fs');
const path = require('path');

// ----------------------------------------------------------- CONFIGURACION
const INTEGRANTES = [
  'Pablo Bustos',
  '[Integrante 2]',
  '[Integrante 3]',
  '[Integrante 4]',
];

const FUENTE = 'Arial';
const MONO = 'Consolas';
const TAM = 22;        // 11 pt (half-points)
const TAM_TABLA = 20;  // 10 pt
const NEGRO = '000000';

// ------------------------------------------------------------- UTILIDADES
// Convierte un texto con marcas **negrita** y `codigo` en una lista de TextRun.
function runs(texto, opts = {}) {
  const size = opts.size ?? TAM;
  const salida = [];
  const marca = /(\*\*[^*]+\*\*|`[^`]+`)/g;
  let desde = 0;
  let m;
  while ((m = marca.exec(texto)) !== null) {
    if (m.index > desde) {
      salida.push(new TextRun({
        text: texto.slice(desde, m.index),
        font: FUENTE, size, color: NEGRO, bold: opts.bold, italics: opts.italics,
      }));
    }
    const tok = m[0];
    if (tok.startsWith('**')) {
      // La negrita puede contener `codigo` adentro, asi que se vuelve a recorrer.
      salida.push(...runs(tok.slice(2, -2), { ...opts, bold: true }));
    } else {
      salida.push(new TextRun({
        text: tok.slice(1, -1),
        font: MONO, size: size - 2, color: NEGRO, bold: opts.bold,
      }));
    }
    desde = m.index + tok.length;
  }
  if (desde < texto.length) {
    salida.push(new TextRun({
      text: texto.slice(desde),
      font: FUENTE, size, color: NEGRO, bold: opts.bold, italics: opts.italics,
    }));
  }
  return salida;
}

const p = (texto, opts = {}) => new Paragraph({
  spacing: { after: opts.after ?? 140, line: 276 },
  alignment: opts.align,
  indent: opts.indent,
  children: runs(texto, opts),
});

const h1 = (texto) => new Paragraph({
  heading: HeadingLevel.HEADING_1,
  spacing: { before: 360, after: 200 },
  children: [new TextRun({ text: texto, font: FUENTE, size: 32, color: NEGRO, bold: true })],
});

const h2 = (texto) => new Paragraph({
  heading: HeadingLevel.HEADING_2,
  spacing: { before: 280, after: 140 },
  children: [new TextRun({ text: texto, font: FUENTE, size: 26, color: NEGRO, bold: true })],
});

// La pregunta de la catedra. Se destaca para poder ubicarla de un vistazo.
const pregunta = (texto) => new Paragraph({
  heading: HeadingLevel.HEADING_3,
  spacing: { before: 260, after: 120 },
  children: [new TextRun({ text: texto, font: FUENTE, size: TAM, color: NEGRO, bold: true })],
});

const vinieta = (texto) => new Paragraph({
  numbering: { reference: 'vinetas', level: 0 },
  spacing: { after: 90, line: 276 },
  children: runs(texto),
});

const numero = (texto) => new Paragraph({
  numbering: { reference: 'numeros', level: 0 },
  spacing: { after: 90, line: 276 },
  children: runs(texto),
});

const codigo = (texto) => new Paragraph({
  spacing: { after: 120, line: 240 },
  indent: { left: convertInchesToTwip(0.3) },
  children: [new TextRun({ text: texto, font: MONO, size: TAM_TABLA, color: NEGRO })],
});

// Observacion o aclaracion al margen del hilo principal.
const nota = (texto) => new Paragraph({
  spacing: { before: 120, after: 160, line: 276 },
  indent: { left: convertInchesToTwip(0.3) },
  children: runs(texto, { italics: true }),
});

const espacio = () => new Paragraph({
  spacing: { after: 0 },
  children: [new TextRun({ text: '', font: FUENTE, size: TAM })],
});

// Tabla con anchos en DXA. Los anchos suman 9360 (6.5" de area util).
function tabla(encabezados, filas, anchos) {
  const celda = (texto, ancho, esEncabezado) => new TableCell({
    width: { size: ancho, type: WidthType.DXA },
    shading: esEncabezado
      ? { type: ShadingType.CLEAR, fill: 'D9D9D9', color: 'auto' }
      : undefined,
    margins: { top: 60, bottom: 60, left: 100, right: 100 },
    children: [new Paragraph({
      spacing: { after: 0, line: 240 },
      children: runs(texto, { size: TAM_TABLA, bold: esEncabezado || undefined }),
    })],
  });

  return new Table({
    columnWidths: anchos,
    width: { size: anchos.reduce((a, b) => a + b, 0), type: WidthType.DXA },
    rows: [
      new TableRow({
        tableHeader: true,
        children: encabezados.map((t, i) => celda(t, anchos[i], true)),
      }),
      ...filas.map((fila) => new TableRow({
        children: fila.map((t, i) => celda(t, anchos[i], false)),
      })),
    ],
  });
}

// ---------------------------------------------------------------- PORTADA
const portada = [
  ...Array(6).fill(null).map(() => espacio()),
  new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { after: 240 },
    children: [new TextRun({
      text: 'Guía de defensa',
      font: FUENTE, size: 56, color: NEGRO, bold: true,
    })],
  }),
  new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { after: 120 },
    children: [new TextRun({
      text: 'Proyecto Changuito',
      font: FUENTE, size: 32, color: NEGRO,
    })],
  }),
  new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { after: 600 },
    children: [new TextRun({
      text: 'Preguntas de la cátedra respondidas contra el código — Etapa 1',
      font: FUENTE, size: 24, color: NEGRO,
    })],
  }),
  p('Aplicaciones Interactivas', { align: AlignmentType.CENTER, after: 80 }),
  p('Trabajo Práctico Obligatorio', { align: AlignmentType.CENTER, after: 600 }),

  new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { after: 160 },
    children: [new TextRun({
      text: 'Integrantes', font: FUENTE, size: 26, color: NEGRO, bold: true,
    })],
  }),
  ...INTEGRANTES.map((n) => p(n, { align: AlignmentType.CENTER, after: 80 })),

  new Paragraph({ children: [new PageBreak()] }),
];

// ------------------------------------------------------------- CONTENIDO
const contenido = [];
const add = (...xs) => contenido.push(...xs);

// ============================================== COMO USAR ESTA GUIA
add(
h1('Cómo usar esta guía'),

p('Este documento recorre las preguntas de guía del PDF de la cátedra y las responde contra el código real del proyecto. No son respuestas de manual: cada una apunta a un archivo concreto que se puede abrir durante la defensa.'),

p('La rúbrica pondera **Comprensión individual al 20%**, el criterio de mayor peso. Lo que se evalúa no es que el sistema funcione, sino poder explicar por qué está hecho así y poder modificarlo en el momento.'),

p('Las preguntas de la cátedra aparecen **en negrita**, y los nombres de clases, métodos, archivos y rutas van en tipografía de ancho fijo para poder buscarlos en el proyecto.'),

espacio(),

tabla(['Tema', 'Qué se pregunta ahí'], [
  ['1. Arquitectura en capas', 'Por qué está dividido así y qué hace cada capa'],
  ['2. MVC', 'Dónde está el Model, la View y el Controller'],
  ['3. DAO', 'Qué problema resuelve y por qué no es lo mismo que ORM'],
  ['4. ORM', 'Mapeo entidad-tabla, relaciones y problemas típicos'],
  ['5. SQL y modelo de datos', 'Claves primarias, relaciones y borrados'],
  ['6. HTTP y la API REST', 'Verbos, códigos de estado, request y response'],
  ['7. Patrones de diseño', 'Cuáles se usaron, por qué, y las alternativas'],
  ['8. Mapeo de endpoints', 'El cuadro método-verbo que pide el material'],
  ['9. Códigos de estado en la demo', 'Cómo reproducir cada código en Postman'],
  ['10. Preguntas preparadas', 'Lo que un evaluador atento va a notar'],
  ['11. Modificar algo en vivo', 'Dónde está cada regla, por si la piden cambiar'],
], [3400, 5960]),
);

// ============================================== 1. ARQUITECTURA
add(
h1('1. Arquitectura en capas'),

pregunta('¿Por qué dividieron el proyecto en estas capas?'),

p('Porque cada una tiene un motivo distinto para cambiar. Si mañana se cambia de MySQL a PostgreSQL, cambia la configuración del dialecto y nada más. Si se agrega un front-end, cambian los Controllers. Si cambia una regla de negocio, cambia un Service. Mezcladas, cualquiera de esos tres cambios tocaría todo el sistema.'),

p('En este proyecto hay una prueba concreta de que la división funciona: **hay dos capas de presentación** —la API REST en `controller/` y el menú en `console/`— y las dos usan exactamente los mismos Services. Ni una regla de negocio está escrita dos veces.'),

pregunta('¿Qué responsabilidad tiene cada capa?'),

tabla(['Capa', 'Paquete', 'Responsabilidad'], [
  ['Modelo', '`model/`', 'Las entidades del dominio y su mapeo a tablas'],
  ['Persistencia', '`repository/`', 'Acceso a datos. Interfaces, sin SQL escrito a mano'],
  ['Negocio', '`service/`', 'Las reglas. No sabe que existe HTTP'],
  ['Comunicación', '`controller/`', 'Traduce HTTP. No valida reglas'],
  ['Presentación', '`console/`', 'Menú de texto. Segundo cliente de los Services'],
  ['Transferencia', '`dto/`', 'Lo que viaja hacia afuera y hacia adentro'],
  ['Errores', '`exception/`', 'Excepciones del dominio y su traducción a HTTP'],
], [1900, 1900, 5560]),

espacio(),

pregunta('¿Qué ocurriría si colocáramos toda la lógica en el Controller?'),

p('Tres cosas concretas en este proyecto:'),

numero('El menú de consola tendría que reimplementar cada regla —el cálculo del total, la validación de stock, el congelamiento de precios— y las dos versiones se irían separando con cada cambio.'),
numero('No se podría probar la lógica sin levantar un servidor web. Los 14 tests unitarios de `DtoTest` y `ManejadorGlobalErroresTest` no necesitan ni base ni contexto de Spring.'),
numero('`PedidoService.confirmar` tiene siete pasos bajo una transacción. En un Controller, la transacción abarcaría también la serialización de la respuesta.'),

pregunta('¿Dónde debería estar una regla de negocio y por qué?'),

p('En el Service. Ejemplo verificable: `ProductoService.descontarStock` está en `ProductoService` y no en `PedidoService`, que es quien lo llama. La razón es que la regla "al llegar a cero, el producto se despublica" tiene que aplicarse **siempre** que baje el stock. Si la resta estuviera repartida entre los Services que tocan stock, habría que acordarse de aplicarla en cada uno.'),

pregunta('¿Qué componente debería modificarse si cambiamos el motor de base de datos?'),

p('`application.properties`: la URL, el driver y el dialecto. Las entidades usan anotaciones JPA estándar y los repositories son interfaces de Spring Data — no hay una sola consulta SQL escrita a mano en el proyecto.'),

nota('La salvedad honesta: `schema_almacen.sql` sí es específico de MySQL (`AUTO_INCREMENT`, `ENGINE`), así que habría que traducirlo. Pero el código Java no cambia.'),
);

// ============================================== 2. MVC
add(
h1('2. MVC'),

pregunta('¿Dónde está el Model en su aplicación?'),

p('En `model/`: las 14 entidades `@Entity`. Cada una se corresponde con una tabla de `schema_almacen.sql`.'),

pregunta('¿Cuál es la responsabilidad del Controller?'),

p('Recibir la petición, delegar en un Service y armar la respuesta con su código de estado. Nada más. Ningún Controller de este proyecto tiene un `try/catch`, ni consulta un repository, ni valida una regla.'),

pregunta('¿Qué diferencia hay entre Controller y Service?'),

p('El Controller sabe de HTTP y no sabe de negocio. El Service sabe de negocio y no sabe de HTTP.'),

p('Se ve en las excepciones: `RecursoNoEncontradoException` no menciona `404` ni conoce la clase `HttpStatus`. Dice que un recurso no existe. La traducción a 404 la hace `ManejadorGlobalErrores`, que es la única clase del proyecto donde una regla de negocio se convierte en un código de estado.'),

p('Y por eso el menú de consola puede capturar esa misma excepción y traducirla a un mensaje en pantalla. Si cargara un `HttpStatus` adentro, la consola arrastraría un concepto inútil para ella.'),

pregunta('¿Por qué la View no debería acceder directamente a la base de datos?'),

p('Porque las reglas dejarían de estar garantizadas. Si el menú consultara la base directamente para descontar stock, se saltearía la validación de stock negativo, el despublicado automático al llegar a cero y el registro del `MovimientoStock`. La base no puede hacer cumplir esas tres cosas; el Service sí.'),
);

// ============================================== 3. DAO
add(
h1('3. DAO'),

pregunta('¿Qué problema resuelve DAO?'),

p('Separar el acceso a datos de la lógica de negocio, para que un Service no tenga consultas mezcladas con reglas.'),

pregunta('¿DAO y ORM son lo mismo?'),

p('**No.** Son dos cosas de niveles distintos:'),

vinieta('**DAO** es un *patrón*: una interfaz que abstrae el acceso a datos. En su forma clásica, con una implementación escrita a mano que arma `PreparedStatement` y recorre un `ResultSet`.'),
vinieta('**ORM** es una *tecnología*: mapea objetos a tablas. Hibernate, en este caso.'),

p('En este proyecto el patrón se llama **Repository**, no DAO, y está resuelto con Spring Data JPA sobre el ORM. **No hay ninguna clase `XxxDAOImpl`**: la implementación la genera Spring en tiempo de ejecución, por proxy, a partir de la interfaz. Está explicado en `repository/package-info.java`.'),

pregunta('¿Qué responsabilidad tiene?'),

p('Ejecutar las consultas y devolver entidades. Nada de reglas.'),

pregunta('¿Qué ocurriría si elimináramos esta capa?'),

p('Cada Service tendría el `EntityManager` adentro y consultas mezcladas con reglas. No se podría razonar sobre ninguna de las dos por separado, ni cambiar la forma de consultar sin tocar la lógica.'),
);

// ============================================== 4. ORM
add(
h1('4. ORM'),

pregunta('¿Qué significa Object-Relational Mapping?'),

p('Traducir entre dos modelos incompatibles: objetos con referencias y herencia, y tablas con filas y claves foráneas. `producto.getCategoria()` se convierte en un JOIN; `productoRepository.save(p)` en un `INSERT` o un `UPDATE`.'),

pregunta('¿Qué relación existe entre una Entity y una tabla?'),

p('Una entidad se mapea a una tabla y cada instancia a una fila. En este proyecto el mapeo es explícito porque **la base ya existía**: `@Table(name = "PRODUCTO")` y `@Column(name = "idProducto")` en cada campo.'),

p('Caso concreto: la clase se llama `ProductoProveedor` pero la tabla es `PRODUCTOXPROVEEDOR`. Sin el `@Table`, Hibernate buscaría una tabla que no existe.'),

pregunta('¿Qué representa una relación @OneToMany?'),

p('Que una fila del lado "uno" se relaciona con varias del lado "muchos". En este proyecto hay exactamente tres, y las tres son **composiciones** (el rombo negro del diagrama): `Carrito → DetalleCarrito`, `Pedido → DetallePedido`, `PedidoProveedor → DetallePedidoProveedor`.'),

p('Que sean composiciones se traduce en dos configuraciones:'),

vinieta('`cascade = ALL` — guardar el padre guarda los hijos.'),
vinieta('`orphanRemoval = true` — sacar un hijo de la colección lo borra de la base.'),

p('Esa es la traducción a código de "el detalle no existe sin el padre".'),

pregunta('¿Qué ventajas tiene utilizar ORM?'),

p('No escribir SQL repetitivo, trabajar con objetos en vez de `ResultSet`, y que cambiar de motor no obligue a reescribir consultas.'),

pregunta('¿Qué problemas puede generar una mala utilización del ORM?'),

p('Tres que aparecieron **realmente** durante el desarrollo de este proyecto:'),

numero('**La estrategia de nombres.** Spring Boot usa por defecto `CamelCaseToUnderscoresNamingStrategy`, que convierte los nombres a snake_case y minúsculas — incluso los declarados a mano. `@Table(name = "CATEGORIA")` terminaba buscando una tabla `categoria`, que en MySQL sobre Linux no es lo mismo. Se detectó con una corrida de `ddl-auto=validate` que falló con `Schema-validation: missing table [categoria]`. Se resolvió con `PhysicalNamingStrategyStandardImpl`.'),
numero('**El problema N+1.** Todos los `@ManyToOne` están en `FetchType.LAZY`. El valor por defecto es `EAGER`: traer un pedido arrastraría su usuario, su medio de pago, y por cada línea el producto y la categoría del producto, en la misma consulta.'),
numero('**`open-in-view`.** Por defecto Spring Boot deja abierta la sesión de Hibernate hasta terminar de renderizar la respuesta, lo que permite cargar una relación LAZY desde el Controller. Eso esconde consultas en una capa que no debería consultar nada. Está en `false`, y por eso los Services devuelven DTOs ya armados.'),

p('Y un cuarto, de mapeo: las columnas `fecha` tienen `DEFAULT CURRENT_TIMESTAMP`, pero ese default **solo actúa si la columna no aparece en el INSERT**, y Hibernate siempre la incluye. Sin asignar la fecha en Java, intentaría insertar `NULL` en una columna `NOT NULL`.'),
);

// ============================================== 5. SQL
add(
h1('5. SQL y modelo de datos'),

pregunta('¿Por qué esta tabla tiene esa clave primaria?'),

p('Todas usan una clave sustituta `INT AUTO_INCREMENT`. No se usó una clave natural —por ejemplo el email en `USUARIO`— porque las claves naturales cambian: si alguien cambia su email, habría que actualizar cada fila que lo referencia.'),

p('En Java se mapea con `@GeneratedValue(strategy = IDENTITY)`, que es el que se corresponde con `AUTO_INCREMENT`. El tipo es `Integer` y no `int` para que una entidad no persistida tenga el id en `null` y no en `0`.'),

pregunta('¿Qué relación existe entre estas tablas?'),

p('Las 14 de `DISEÑO.md` §3. Las más importantes:'),

vinieta('`PRODUCTO → CATEGORIA`: un producto pertenece a una categoría.'),
vinieta('`PEDIDO → USUARIO`: sobre esta relación se arma el historial.'),
vinieta('`DETALLEPEDIDO → PEDIDO` y `→ PRODUCTO`: la línea pertenece al pedido y referencia un producto.'),
vinieta('`PRODUCTOXPROVEEDOR`: clase asociativa que resuelve el N:N entre producto y proveedor. Es una entidad y no un `@ManyToMany` porque tiene atributo propio, `precioCompra`: el mismo producto cuesta distinto según quién lo provea, y una tabla intermedia generada por el ORM no puede llevar columnas extra.'),

pregunta('¿Qué sucede cuando eliminás este registro?'),

p('Depende de cuál, y las diferencias son decisiones de diseño:'),

tabla(['Entidad', 'Qué pasa', 'Por qué'], [
  ['`Producto`', '**Baja lógica**', 'Los `DetallePedido` de comprobantes emitidos lo referencian'],
  ['`Proveedor`', '**Baja lógica**', 'Puede tener órdenes de compra históricas'],
  ['`Categoria`', 'Borrado físico, **rechazado con 409** si tiene productos', 'La FK lo impediría; preguntar antes da un mensaje que se entiende'],
  ['`Pedido`', '**No se puede**', 'Es un comprobante. La ruta responde 405'],
  ['`DetalleCarrito`', 'Se borra solo', '`orphanRemoval` de la composición'],
], [1700, 3300, 4360]),

espacio(),

pregunta('¿Dónde se está realizando realmente la persistencia?'),

p('En MySQL. Hibernate traduce; la base guarda. Se puede ver el SQL generado poniendo `spring.jpa.show-sql=true`, que está activo por defecto salvo en el perfil `consola`.'),
);

// ============================================== 6. HTTP / API
add(
h1('6. HTTP y la API REST'),

pregunta('¿Qué diferencia hay entre GET y POST?'),

p('GET consulta y no modifica nada; POST crea. Y hay una diferencia de efecto: POST dos veces crea dos recursos, GET dos veces devuelve lo mismo.'),

p('Un detalle del proyecto que vale la pena: **el login es POST aunque solo consulte**. Las credenciales viajan en el cuerpo; con GET irían en la URL y terminarían en el historial del navegador y en los logs de acceso del servidor.'),

pregunta('¿Por qué utilizaron este endpoint?'),

p('Ejemplos con su razón:'),

vinieta('`GET /productos` contra `GET /productos/todos` — son **dos rutas y no un flag** porque son dos vistas con propósito distinto: el cliente no debería poder pedir la del administrador cambiando un query param. En cambio `GET /proveedores?incluirInactivos=true` **sí** es un flag, porque ahí las dos vistas son del administrador.'),
vinieta('`POST /pedidos/usuario/{id}` — la confirmación crea un pedido, así que el recurso es `/pedidos`.'),
vinieta('`PATCH /productos/{id}/activar` — PATCH y no PUT porque cambia un solo aspecto del recurso, no lo reemplaza.'),
vinieta('El `{idUsuario}` en las rutas del carrito es consecuencia de no tener sesión. Con JWT saldría del token y desaparecería de la URL.'),

pregunta('¿Qué significa un HTTP 404?'),

p('Que el recurso pedido no existe. La petición estaba bien formada.'),

p('Conviene tener clara la diferencia con el 409, que es la que más se usa acá:'),

tabla(['Código', 'Significa', 'Ejemplo del proyecto'], [
  ['**400**', 'El pedido está mal escrito', 'Falta un campo, precio en cero, JSON roto'],
  ['**401**', 'No sé quién sos', 'Contraseña incorrecta'],
  ['**404**', 'El recurso no existe', '`GET /productos/999999`'],
  ['**405**', 'El recurso existe, el verbo no se permite', '`DELETE /pedidos/3`'],
  ['**409**', 'Todo bien, pero choca con el estado actual', 'Sin stock, email ya tomado'],
  ['**500**', 'Se rompió algo nuestro', 'Único que culpa al servidor'],
], [1200, 4000, 4160]),

espacio(),

p('El 409 y el 400 se confunden fácil. La diferencia: un 400 no se arregla reintentando, un 409 quizás sí —si alguien repone stock, la misma petición funciona.'),

pregunta('¿Qué información viaja en el request?'),

p('El método, la ruta, los query params, las cabeceras (acá `Content-Type: application/json`) y el cuerpo. Los DTO de `dto/request/` definen exactamente qué se acepta en el cuerpo, y sus anotaciones de Bean Validation lo verifican antes de que el método del Controller se ejecute.'),

pregunta('¿Qué devuelve el servidor?'),

p('Un código de estado, cabeceras y un cuerpo JSON. Los 201 incluyen la cabecera `Location` con la URL del recurso creado. Los 204 no tienen cuerpo. Todos los errores salen con el mismo formato, `ErrorResponse`, para que un cliente pueda procesarlos sin averiguar primero cuál fue.'),

pregunta('¿Qué formato de archivo usamos y por qué no otro?'),

p('JSON. Es liviano, lo parsea JavaScript nativamente —lo que importa para la Etapa 2— y Spring lo serializa solo con Jackson. XML sería más verboso y necesitaría configuración extra sin aportar nada acá.'),
);

// ============================================== 7. DISEÑO
add(
h1('7. Patrones de diseño'),

pregunta('¿Qué patrón están utilizando?'),

p('Tres, y los tres resuelven un problema concreto de este proyecto:'),

numero('**Repository** (`repository/`) — 14 interfaces `JpaRepository`. Abstrae el acceso a datos.'),
numero('**DTO** (`dto/`) — objetos de transferencia con su `desdeEntidad` estático.'),
numero('**Factory** (`service/PedidoFactory`) — construye el pedido desde el carrito.'),

p('**Strategy y Observer no están en esta entrega.** Strategy se justificaba con los medios de pago, que quedaron fuera de alcance: sin algoritmos de cobro que intercambiar, montar la estructura sería andamiaje vacío. Observer se justificaba con el ciclo completo de reposición de proveedores, también fuera de alcance; el descuento de stock al confirmar se implementa directo en `PedidoService`.'),

pregunta('¿Por qué eligieron ese patrón? ¿Qué problema solucionaría?'),

vinieta('**Repository** — sin él, cada Service tendría el `EntityManager` adentro. Los Services dependen de una interfaz, no de una implementación con SQL: es inversión de dependencias.'),
vinieta('**DTO** — resuelve tres cosas a la vez: `UsuarioDTO` no tiene dónde poner la contraseña, con `open-in-view=false` devolver una entidad con relaciones LAZY falla al serializar, y el contrato de la API queda desacoplado del modelo.'),
vinieta('**Factory** — armar un pedido no es instanciar un objeto: hay que recorrer las líneas, congelar precios, recalcular subtotales y sumar el total. Es lógica de creación no trivial (GRASP Creator), y tenerla aparte evita que `PedidoService.confirmar` sea un método de cincuenta líneas.'),

pregunta('¿Podrían haberlo hecho de otra manera?'),

p('Sí, y conviene decir cuál era la alternativa:'),

vinieta('En vez de Repository, DAOs manuales con JDBC. Funcionaría, pero serían cientos de líneas de `PreparedStatement` para lo que Spring Data resuelve declarando una interfaz.'),
vinieta('En vez de DTOs, exponer las entidades con `@JsonIgnore` sobre la contraseña. Resolvería el ocultamiento pero no el lazy-loading, y ataría el JSON al modelo.'),
vinieta('En vez de Factory, armar el pedido dentro de `PedidoService`. Funcionaría; sería un método largo con dos responsabilidades.'),

pregunta('¿Qué ventaja aporta esta decisión?'),

p('La prueba más concreta: **agregar el menú de consola no requirió tocar una sola línea de lógica de negocio**. Se escribieron tres clases de presentación en `console/` que llaman a los mismos Services que la API REST. Si la lógica hubiera estado en los Controllers, habría habido que reescribirla entera.'),
);

// ============================================== 8. MAPEO DE ENDPOINTS
add(
h1('8. El mapeo de endpoints que pide el material'),

p('La diapositiva de "Mapeo de Endpoints" pide relacionar los métodos del DAO con los verbos HTTP. Este es el cuadro con nuestro código:'),

tabla(['Método del Service', 'Verbo', 'Endpoint', 'Qué hace'], [
  ['`listarCatalogo()`', 'GET', '`/api/productos`', 'Lista completa'],
  ['`obtener(id)`', 'GET', '`/api/productos/{id}`', 'Uno por id'],
  ['`crear(request)`', 'POST', '`/api/productos`', 'Crea. 201 + `Location`'],
  ['`actualizar(id, request)`', 'PUT', '`/api/productos/{id}`', 'Reemplaza'],
  ['`darDeBaja(id)`', 'DELETE', '`/api/productos/{id}`', '204'],
], [2500, 1000, 3300, 2560]),

espacio(),

p('Y el desafío de la diapositiva —"si tenían `buscarPorPrecioMayorA(double)`, ¿cómo lo expondrían?"— está resuelto en dos lugares del proyecto con `@RequestParam`: `/api/productos?idCategoria=1` y `/api/productos/stock?umbral=5`.'),
);

// ============================================== 9. CODIGOS DE ESTADO
add(
h1('9. Los códigos de estado en la demo'),

p('Cada código con la petición exacta que lo produce, para tenerla lista en Postman:'),

tabla(['Código', 'Cómo reproducirlo en la demo'], [
  ['**201**', '`POST /api/productos` con un body válido'],
  ['**204**', '`DELETE /api/categorias/{id}`'],
  ['**400**', 'Borrar una coma del JSON del Body — el ejercicio exacto de la cátedra'],
  ['**415**', 'Poner el Body en modo **Text** en vez de JSON'],
  ['**401**', '`POST /api/auth/login` con la contraseña mal'],
  ['**404**', '`GET /api/productos/999999`'],
  ['**405**', '`DELETE /api/pedidos/1`'],
  ['**409**', 'Agregar al carrito más unidades de las que hay'],
], [1400, 7960]),
);

// ============================================== 10. PREGUNTAS PREPARADAS
add(
h1('10. Preguntas que conviene tener preparadas'),

p('Cosas del proyecto que un evaluador atento va a notar.'),

pregunta('¿Por qué las entidades son clases y los DTO son records?'),

p('Porque JPA necesita instanciar la entidad por reflexión y poblarla: exige constructor sin argumentos y setters. Un DTO es lo contrario — se construye una vez, completo, y no debería mutar. El `record` da campos finales y ningún setter.'),

pregunta('¿Por qué hay un DTO que no está en DISEÑO.md?'),

p('`MovimientoStockDTO`. Es técnicamente necesario: la entidad tiene una relación LAZY con `Producto` y con `open-in-view=false` no se puede serializar. `Categoria` y `Proveedor` sí se exponen como entidades porque no tienen relaciones que resolver — la diferencia no es de criterio sino de necesidad.'),

pregunta('¿Por qué modificaron el esquema si dijeron que no se tocaba?'),

p('Dos columnas, las dos porque una regla las necesitaba y no tenían dónde vivir:'),

vinieta('`PRODUCTO.disponible` — `DISEÑO.md` §4 pide baja lógica y `CONTEXTO_NEGOCIO.md` §5 pide marcar el producto como no disponible al agotarse.'),
vinieta('`PROVEEDOR.activo` — la baja de proveedores también se resolvió como lógica.'),

p('Se llaman distinto porque no son el mismo concepto: `disponible` indica si el producto se puede comprar y lo apagan dos cosas (la baja del admin y el stock en cero); `activo` indica solo si se sigue operando con el proveedor.'),

pregunta('¿Cómo garantizan que el stock nunca quede negativo?'),

p('Se valida antes de descontar, en dos momentos: al agregar al carrito (informativo) y al confirmar (decisivo). Y toda la confirmación corre en una transacción: si falla la tercera línea, no queda nada a medio hacer. Hay un test, `elRechazoNoDejaRastro`, que verifica exactamente eso.'),

pregunta('¿Por qué el carrito no reserva stock?'),

p('Porque dos personas mirando el mismo producto sin intención real de comprar bloquearían mercadería. La validación real ocurre al confirmar, que es el momento en que la compra es intencional. Hay un test, `agregarNoDescuentaStock`, que comprueba que tras agregar 4 unidades el stock sigue en 10.'),

pregunta('¿Por qué las rutas llevan /api?'),

p('Para separar la API de cualquier recurso que el servidor sirva por fuera de ella. Hoy conviven con la documentación en `/docs` y `/v3/api-docs`, y en la Etapa 2, cuando el front-end se sirva desde el mismo host, el prefijo evita que una ruta de la interfaz choque con una de la API. Es además la convención que usa el material de la cátedra.'),
);

// ============================================== 11. MODIFICAR EN VIVO
add(
h1('11. Si te piden modificar algo en vivo'),

p('Lo más probable es que sea una regla de negocio. La respuesta casi siempre está en un Service:'),

tabla(['Pedido', 'Dónde'], [
  ['Cambiar cuándo un producto deja de estar disponible', '`ProductoService.descontarStock`'],
  ['Cambiar cómo se calcula el total del carrito', '`CarritoService.recalcular`'],
  ['Cambiar el estado con que nace un pedido', '`PedidoService.ESTADO_PAGADO`'],
  ['Agregar una validación a un campo de entrada', 'El record de `dto/request/`'],
  ['Cambiar el código HTTP de un error', '`ManejadorGlobalErrores`'],
  ['Agregar un filtro de búsqueda', 'Un método nuevo en el repository, por nombre'],
], [5000, 4360]),
);

// ------------------------------------------------------------- DOCUMENTO
const doc = new Document({
  creator: 'Proyecto Changuito',
  title: 'Guía de defensa - Proyecto Changuito',
  description: 'Preguntas de defensa respondidas contra el codigo - TPO Aplicaciones Interactivas',
  styles: {
    default: {
      document: { run: { font: FUENTE, size: TAM, color: NEGRO } },
    },
  },
  numbering: {
    config: [
      {
        reference: 'vinetas',
        levels: [{
          level: 0,
          format: LevelFormat.BULLET,
          text: '•',
          alignment: AlignmentType.LEFT,
          style: {
            paragraph: { indent: { left: convertInchesToTwip(0.35), hanging: convertInchesToTwip(0.2) } },
            run: { font: FUENTE, size: TAM, color: NEGRO },
          },
        }],
      },
      {
        reference: 'numeros',
        levels: [{
          level: 0,
          format: LevelFormat.DECIMAL,
          text: '%1.',
          alignment: AlignmentType.LEFT,
          style: {
            paragraph: { indent: { left: convertInchesToTwip(0.35), hanging: convertInchesToTwip(0.25) } },
            run: { font: FUENTE, size: TAM, color: NEGRO },
          },
        }],
      },
    ],
  },
  sections: [{
    properties: {
      page: {
        size: { width: 12240, height: 15840 },   // US Letter
        margin: { top: 1440, right: 1440, bottom: 1440, left: 1440 },
      },
    },
    footers: {
      default: new Footer({
        children: [new Paragraph({
          alignment: AlignmentType.CENTER,
          children: [new TextRun({
            children: [PageNumber.CURRENT],
            font: FUENTE, size: TAM_TABLA, color: NEGRO,
          })],
        })],
      }),
    },
    children: [...portada, ...contenido],
  }],
});

Packer.toBuffer(doc).then((buffer) => {
  const salida = path.join(__dirname, 'Defensa_Changuito.docx');
  fs.writeFileSync(salida, buffer);
  console.log('Defensa_Changuito.docx generado (' + buffer.length + ' bytes)');
});
