const {
  Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType,
  Table, TableRow, TableCell, WidthType, ShadingType, BorderStyle,
  PageBreak, LevelFormat, convertInchesToTwip,
} = require('docx');
const fs = require('fs');

// ----------------------------------------------------------- CONFIGURACION
const INTEGRANTES = [
  'Pablo Bustos',
  '[Integrante 2]',
  '[Integrante 3]',
  '[Integrante 4]',
];

const FUENTE = 'Arial';
const TAM = 22;        // 11 pt (half-points)
const NEGRO = '000000';

// ------------------------------------------------------------- UTILIDADES
const p = (texto, opts = {}) => new Paragraph({
  spacing: { after: opts.after ?? 120, line: 276 },
  alignment: opts.align,
  indent: opts.indent,
  children: [new TextRun({
    text: texto, font: FUENTE, size: opts.size ?? TAM,
    color: NEGRO, bold: opts.bold, italics: opts.italics,
  })],
});

// Parrafo con tramos en negrita: p2([['Texto normal ', false], ['negrita', true]])
const pMix = (tramos, opts = {}) => new Paragraph({
  spacing: { after: opts.after ?? 120, line: 276 },
  alignment: opts.align,
  children: tramos.map(([t, b]) => new TextRun({
    text: t, font: FUENTE, size: TAM, color: NEGRO, bold: !!b,
  })),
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

const h3 = (texto) => new Paragraph({
  heading: HeadingLevel.HEADING_3,
  spacing: { before: 200, after: 100 },
  children: [new TextRun({ text: texto, font: FUENTE, size: TAM, color: NEGRO, bold: true })],
});

const vinieta = (texto) => new Paragraph({
  numbering: { reference: 'vinetas', level: 0 },
  spacing: { after: 80, line: 276 },
  children: [new TextRun({ text: texto, font: FUENTE, size: TAM, color: NEGRO })],
});

const codigo = (texto) => new Paragraph({
  spacing: { after: 100, line: 240 },
  indent: { left: convertInchesToTwip(0.3) },
  children: [new TextRun({ text: texto, font: 'Consolas', size: 20, color: NEGRO })],
});

const espacio = () => p('', { after: 0 });

// Tabla con anchos en DXA. anchos suma 9360 (6.5" de area util).
function tabla(encabezados, filas, anchos) {
  const celda = (texto, ancho, esEncabezado) => new TableCell({
    width: { size: ancho, type: WidthType.DXA },
    shading: esEncabezado
      ? { type: ShadingType.CLEAR, fill: 'D9D9D9', color: 'auto' }
      : undefined,
    margins: { top: 60, bottom: 60, left: 100, right: 100 },
    children: [new Paragraph({
      spacing: { after: 0, line: 240 },
      children: [new TextRun({
        text: texto, font: FUENTE, size: 20, color: NEGRO, bold: esEncabezado,
      })],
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
      text: 'Documentación de proyecto Changuito',
      font: FUENTE, size: 56, color: NEGRO, bold: true,
    })],
  }),
  new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { after: 120 },
    children: [new TextRun({
      text: 'Sistema de e-commerce para almacén',
      font: FUENTE, size: 28, color: NEGRO,
    })],
  }),
  new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { after: 600 },
    children: [new TextRun({
      text: 'Back-end y persistencia — Etapa 1',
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
const contenido = [

// ===================================================== 1. QUE ES EL SISTEMA
h1('1. Qué es el sistema'),

p('Changuito es el back-end de un sistema de e-commerce para un almacén de barrio. Resuelve dos problemas conectados: que el cliente pueda comprar de forma simple con un carrito, y que el control de stock del almacén no dependa de que alguien lo revise a mano.'),

p('El sistema conecta automáticamente la venta con el inventario. Cuando un cliente confirma una compra, el stock se descuenta solo, queda registrado el movimiento, y si un producto llega a cero unidades deja de ofrecerse en el catálogo sin que nadie intervenga.'),

h2('Alcance de esta entrega'),

p('Esta primera etapa cubre el back-end y la persistencia. No incluye front-end: la comunicación se demuestra mediante peticiones HTTP reales contra el servidor.'),

pMix([['Del lado del cliente: ', true], ['ver el catálogo de productos, agregar productos al carrito, consultar el total, modificar o quitar lo que agregó, confirmar la compra y ver su historial.']]),

pMix([['Del lado del administrador: ', true], ['alta, modificación y baja de productos; alta, baja y consulta de proveedores; y visualización del stock con alertas de reposición.']]),

h2('Tecnologías'),

tabla(
  ['Componente', 'Tecnología', 'Para qué'],
  [
    ['Lenguaje', 'Java 21', 'Lenguaje del back-end'],
    ['Framework', 'Spring Boot 3.5.16', 'Servidor web, inyección de dependencias, configuración'],
    ['Persistencia', 'Spring Data JPA / Hibernate', 'Mapeo objeto-relacional (ORM)'],
    ['Base de datos', 'MySQL 8', 'Almacenamiento de los datos'],
    ['Comunicación', 'HTTP + JSON', 'Protocolo y formato de intercambio'],
    ['Documentación', 'springdoc-openapi (Swagger)', 'Documentación viva de los endpoints'],
    ['Build', 'Maven', 'Compilación y gestión de dependencias'],
    ['Pruebas', 'JUnit 5 + MockMvc', '80 pruebas automatizadas'],
  ],
  [1900, 3200, 4260]),

espacio(),

// ===================================================== 2. ARQUITECTURA
h1('2. Arquitectura por capas'),

p('El proyecto está dividido en capas, cada una con una única responsabilidad. Una petición atraviesa siempre las mismas capas, en un solo sentido, y cada capa solo conoce a la que está inmediatamente debajo.'),

codigo('HTTP  →  Controller  →  Service  →  Repository  →  MySQL'),

h2('Qué hace cada capa'),

tabla(
  ['Capa', 'Paquete', 'Responsabilidad'],
  [
    ['Modelo', 'model', 'Las entidades del dominio y su mapeo a las tablas'],
    ['Persistencia', 'repository', 'Acceso a datos. Interfaces, sin SQL escrito a mano'],
    ['Negocio', 'service', 'Las reglas del dominio. No sabe que existe HTTP'],
    ['Comunicación', 'controller', 'Traduce HTTP. No valida reglas de negocio'],
    ['Transferencia', 'dto', 'Los objetos que viajan hacia afuera y hacia adentro'],
    ['Errores', 'exception', 'Excepciones propias y su traducción a códigos HTTP'],
    ['Presentación', 'console', 'Menú de texto, segundo cliente de los servicios'],
    ['Configuración', 'config', 'CORS, Swagger, contraseñas, carga de datos'],
  ],
  [1700, 1900, 5760]),

espacio(),

h2('Por qué esta división'),

p('Cada capa tiene un motivo distinto para cambiar. Si se cambia de motor de base de datos, cambia la configuración del dialecto y nada más. Si se agrega un front-end, cambian los controllers. Si cambia una regla de negocio, cambia un service. Mezcladas, cualquiera de esos tres cambios obligaría a tocar todo el sistema.'),

p('En este proyecto hay una prueba concreta de que la división funciona: existen dos capas de presentación distintas —la API REST y un menú de consola— y ambas consumen exactamente los mismos servicios. Ninguna regla de negocio está escrita dos veces.'),

// ===================================================== 3. SPRING
h1('3. Spring y sus componentes'),

p('Spring Boot administra el ciclo de vida de los objetos del sistema. En lugar de que cada clase instancie manualmente lo que necesita, el framework crea los objetos y se los entrega a quien los pide. Eso es la inyección de dependencias.'),

h2('@RestController — la capa de comunicación'),

p('Declara que la clase atiende peticiones de red y que lo que devuelvan sus métodos se convierte automáticamente a JSON. Un controller de este proyecto hace tres cosas y nada más: recibe la petición, delega en un service y arma la respuesta con su código de estado.'),

codigo('@RestController'),
codigo('@RequestMapping("/api/productos")'),
codigo('public class ProductoController {'),
codigo(''),
codigo('    private final ProductoService productoService;'),
codigo(''),
codigo('    @GetMapping("/{id}")'),
codigo('    public ProductoDTO obtener(@PathVariable Integer id) {'),
codigo('        return productoService.obtener(id);'),
codigo('    }'),
codigo('}'),

espacio(),

p('Las anotaciones que aparecen:'),

vinieta('@RequestMapping define la ruta base de la clase.'),
vinieta('@GetMapping, @PostMapping, @PutMapping, @PatchMapping y @DeleteMapping asocian un método Java a un verbo HTTP.'),
vinieta('@PathVariable vincula el valor dinámico de la URL —lo que va entre llaves— con un parámetro del método.'),
vinieta('@RequestBody convierte el JSON que llega en el cuerpo de la petición a un objeto Java.'),
vinieta('@RequestParam toma un parámetro de consulta de la URL, como en /api/productos?idCategoria=1.'),
vinieta('@Valid dispara la validación de los datos de entrada antes de que el método se ejecute.'),

h2('@Service — la lógica de negocio'),

p('Es donde viven las reglas del dominio. Un service no sabe que existe HTTP ni que existe una consola: recibe datos, aplica reglas, usa los repositories y devuelve un resultado. Cuando una regla no se cumple lanza una excepción, sin decidir qué código de estado corresponde.'),

p('Esa independencia es lo que permite que la misma lógica atienda dos capas de presentación sin duplicar una sola regla.'),

p('Los services llevan además la anotación @Transactional. La unidad de trabajo es la operación de negocio completa, no cada consulta suelta: si una operación toca varias tablas y algo falla en el medio, se deshace todo.'),

h2('@Repository — el acceso a datos'),

p('Cada repository es una interfaz que extiende JpaRepository y con eso hereda el CRUD completo sin escribir una línea: save, findById, findAll, deleteById, count y existsById.'),

codigo('@Repository'),
codigo('public interface ProductoRepository extends JpaRepository<Producto, Integer> {'),
codigo(''),
codigo('    List<Producto> findByDisponibleTrue();'),
codigo(''),
codigo('    List<Producto> findByDisponibleTrueAndCategoria_IdCategoria(Integer id);'),
codigo('}'),

espacio(),

p('Spring Data deriva el SQL del nombre del método. findByDisponibleTrue se traduce en WHERE disponible = true, y el guion bajo navega una relación entre entidades, generando un JOIN. Si un nombre no se puede interpretar, la aplicación no arranca: el error aparece al levantar el contexto y no cuando un usuario llama al endpoint.'),

h2('El ORM: entidades y tablas'),

p('Hibernate traduce entre objetos Java y filas de la base. Cada clase anotada con @Entity se corresponde con una tabla, y cada instancia con una fila.'),

codigo('@Entity'),
codigo('@Table(name = "PRODUCTO")'),
codigo('public class Producto {'),
codigo(''),
codigo('    @Id'),
codigo('    @GeneratedValue(strategy = GenerationType.IDENTITY)'),
codigo('    @Column(name = "idProducto")'),
codigo('    private Integer idProducto;'),
codigo(''),
codigo('    @ManyToOne(fetch = FetchType.LAZY, optional = false)'),
codigo('    @JoinColumn(name = "idCategoria", nullable = false)'),
codigo('    private Categoria categoria;'),
codigo('}'),

espacio(),

vinieta('@Entity marca la clase como persistente.'),
vinieta('@Table la vincula con su tabla. Es necesario porque las tablas están en mayúsculas y las clases no.'),
vinieta('@Id declara la clave primaria, y @GeneratedValue con estrategia IDENTITY delega su generación al AUTO_INCREMENT de MySQL.'),
vinieta('@Column mapea el atributo a su columna y replica en el código las restricciones del esquema.'),
vinieta('@ManyToOne y @JoinColumn declaran una relación y la columna de clave foránea que la sostiene.'),

p('Una decisión importante: la base de datos se crea a partir del script SQL y no a partir de las entidades. La configuración lleva spring.jpa.hibernate.ddl-auto=none, de modo que Hibernate no crea ni modifica tablas, solo mapea contra el esquema que ya existe.'),

// ===================================================== 4. MODELO
h1('4. Modelo de datos'),

p('El dominio está modelado con catorce entidades, una por cada tabla del esquema.'),

tabla(
  ['Entidad', 'Qué representa'],
  [
    ['Usuario / Rol', 'Persona registrada y su rol: Cliente o Administrador'],
    ['Categoria', 'Agrupación de productos para filtrar el catálogo'],
    ['Producto', 'Entidad central: catálogo, carrito y stock'],
    ['Proveedor', 'Quien abastece al almacén'],
    ['ProductoProveedor', 'Clase asociativa: qué proveedor abastece qué producto'],
    ['Carrito / DetalleCarrito', 'Carrito transitorio del usuario y sus líneas'],
    ['Pedido / DetallePedido', 'Comprobante de compra y sus líneas'],
    ['PedidoProveedor / Detalle', 'Orden de compra a un proveedor'],
    ['MedioPago', 'Medio con el que se abona el pedido'],
    ['MovimientoStock', 'Auditoría de toda entrada y salida de stock'],
  ],
  [3000, 6360]),

espacio(),

h2('Relaciones'),

p('Las relaciones se declaran del lado que tiene la clave foránea. Por ejemplo, Producto conoce a su Categoria, pero Categoria no tiene una lista de productos: ninguna regla de negocio necesita recorrer la relación al revés, y una relación bidireccional obligaría a mantener los dos lados sincronizados a mano.'),

p('Las únicas excepciones son tres composiciones, donde el padre sí gobierna el ciclo de vida de los hijos: Carrito con sus DetalleCarrito, Pedido con sus DetallePedido, y PedidoProveedor con sus DetallePedidoProveedor. En esos casos el detalle no existe sin su padre, y eso se traduce en dos configuraciones del ORM: cascade, que propaga el guardado y el borrado, y orphanRemoval, que borra de la base la línea que se saca de la colección.'),

h2('Decisiones de modelado'),

pMix([['Todo lo monetario usa BigDecimal. ', true], ['Las columnas son DECIMAL(10,2) y el punto flotante binario no representa exactamente los decimales: 0.1 + 0.2 no da 0.3. Con dinero ese error se acumula.']]),

pMix([['Las claves primarias son sustitutas. ', true], ['Todas son INT AUTO_INCREMENT. No se usó una clave natural como el email porque las claves naturales cambian, y habría que actualizar cada fila que las referencia.']]),

pMix([['ProductoProveedor es una entidad y no un @ManyToMany. ', true], ['La relación tiene un atributo propio, el precio de compra, que no pertenece al producto ni al proveedor sino al vínculo entre ambos: el mismo producto cuesta distinto según quién lo provea. Una tabla intermedia generada por el ORM no puede llevar columnas extra.']]),
];

contenido.push(

// ===================================================== 5. PATRONES
h1('5. Patrones de diseño aplicados'),

p('Se aplicaron tres patrones. Cada uno resuelve un problema concreto del proyecto, no se incorporaron por completar una lista.'),

h2('Repository'),

pMix([['Problema que resuelve: ', true], ['separar el acceso a datos de la lógica de negocio, para que un service no tenga consultas SQL mezcladas con reglas.']]),

p('Se implementa con catorce interfaces que extienden JpaRepository. No existe ninguna clase con SQL escrito a mano. Conviene aclarar la diferencia con DAO, porque suelen confundirse: DAO es el patrón manual, con una interfaz y una implementación que arma PreparedStatement y recorre un ResultSet. Repository es cómo Spring Data JPA resuelve el mismo problema apoyándose en el ORM, y la implementación la genera el framework en tiempo de ejecución a partir de la interfaz.'),

pMix([['Qué aporta: ', true], ['los services dependen de una interfaz, no de una implementación concreta. Si cambiara el motor de base de datos, cambiaría la configuración del dialecto y no la lógica de negocio.']]),

h2('DTO (Data Transfer Object)'),

pMix([['Problema que resuelve: ', true], ['tres cosas a la vez.']]),

vinieta('Evita filtrar datos. La entidad Usuario tiene el hash de la contraseña; UsuarioDTO simplemente no tiene dónde ponerlo, así que no hay forma de exponerlo por descuido.'),
vinieta('Evita errores de carga diferida. La aplicación corre con open-in-view desactivado: la sesión de Hibernate se cierra al salir del service, y serializar ahí una entidad con relaciones sin resolver falla. El DTO se arma dentro del service, con la sesión abierta.'),
vinieta('Desacopla el contrato de la API del modelo. Renombrar un atributo de una entidad no debería cambiarle el JSON al cliente.'),

p('Los DTO se dividen en dos grupos. Los de salida son lo que la API devuelve, y cada uno tiene un método estático desdeEntidad que concentra la conversión en un solo lugar. Los de entrada son lo que la API recibe, y son los que llevan las anotaciones de validación.'),

p('Están separados a propósito: lo que entra no tiene identificador, puede venir incompleto y hay que desconfiar de ello; lo que sale ya pasó por el service y está persistido.'),

h2('Factory'),

pMix([['Problema que resuelve: ', true], ['armar un pedido a partir de un carrito no es instanciar un objeto. Hay que recorrer cada línea del carrito, crear su contraparte en el pedido, congelar el precio unitario del producto en ese instante, recalcular cada subtotal y sumar el total.']]),

p('Es lógica de creación no trivial, y por eso vive en su propia clase, PedidoFactory, en lugar de engordar el service. La factory construye la estructura del pedido; el estado y la validación de stock quedan en el service, porque son política de negocio.'),

h2('Sobre los patrones no incluidos'),

p('Strategy se justificaba con los distintos medios de pago, que quedaron fuera del alcance de esta entrega: sin algoritmos de cobro que intercambiar, montar la estructura sería código sin uso. Observer se justificaba con el ciclo completo de reposición de proveedores, también fuera de alcance. Ambos se incorporarán cuando el caso de uso que los sostiene exista.'),

// ===================================================== 6. LOGICA DE NEGOCIO
h1('6. Lógica de negocio'),

p('Las reglas del dominio viven en la capa de servicios. Estas son las principales.'),

h2('El carrito no reserva stock'),

p('Agregar un producto al carrito no descuenta nada. Se valida que haya stock suficiente en ese momento para avisar temprano, pero es informativo: entre que alguien agrega algo y confirma, otro cliente pudo llevarse las últimas unidades.'),

p('La validación que decide es la de la confirmación. Si el carrito reservara, dos personas mirando el mismo producto sin intención real de comprar bloquearían mercadería.'),

h2('El precio queda congelado en el comprobante'),

p('Cada línea de un pedido guarda su propio precio unitario, copiado del producto al momento de confirmar. Si después cambia el precio del producto, el comprobante sigue diciendo lo que el cliente pagó.'),

p('Es la diferencia de fondo con el carrito, que siempre lee el precio vigente: el carrito todavía no es una compra, el pedido es un comprobante que tiene que poder reimprimirse idéntico meses después.'),

h2('La confirmación es atómica'),

p('Confirmar una compra hace siete cosas, todas bajo una única transacción:'),

vinieta('Verifica que el carrito exista y tenga líneas.'),
vinieta('Valida el stock de todas las líneas antes de tocar nada.'),
vinieta('Arma el pedido con la factory, congelando los precios.'),
vinieta('Lo marca como pagado y lo persiste.'),
vinieta('Descuenta el stock de cada producto.'),
vinieta('Registra un movimiento de stock de salida por línea.'),
vinieta('Vacía el carrito, conservando la entidad para la próxima compra.'),

p('No puede quedar un pedido creado con el stock sin descontar, ni el stock descontado sin comprobante que lo justifique: o pasan las siete cosas, o no pasa ninguna.'),

p('La validación previa del paso 2 podría parecer redundante, ya que la transacción revierte igual si algo falla. Pero cambia el mensaje de error: sin ese recorrido previo, un carrito con tres productos donde falla el tercero habría descontado los dos primeros antes de darse cuenta.'),

h2('El stock nunca queda negativo, y se despublica solo'),

p('Antes de descontar se valida que la cantidad solicitada no supere el stock disponible. Y cuando el stock de un producto llega a cero, el producto se marca automáticamente como no disponible: deja de aparecer en el catálogo y no se puede seguir comprando.'),

p('Esa regla vive en ProductoService y no en quien la invoca. Si la resta estuviera repartida entre los servicios que tocan stock, habría que recordar aplicar la condición en cada uno.'),

h2('El stock no se edita a mano'),

p('El endpoint de modificación de productos recibe el campo de stock —porque el mismo objeto sirve para el alta— pero lo descarta. El stock solo cambia por eventos de negocio. Si se pudiera editar manualmente, el número y los movimientos de auditoría contarían historias distintas.'),

h2('Las bajas son lógicas'),

p('Dar de baja un producto o un proveedor no borra la fila: apaga una bandera. Los detalles de comprobantes ya emitidos referencian al producto, y borrarlo los dejaría huérfanos. Un comprobante tiene que poder reimprimirse años después.'),

p('El borrado físico sí existe, en las categorías, y está protegido: si la categoría tiene productos asignados se rechaza la operación con un mensaje claro, en lugar de dejar que explote la restricción de clave foránea.'),

h2('Seguridad de las credenciales'),

p('Las contraseñas se guardan hasheadas con BCrypt. El hash no es reversible: ni el sistema puede recuperar la contraseña original. Al iniciar sesión se vuelve a hashear lo que el usuario escribió, usando la sal almacenada, y se comparan los resultados.'),

p('Además, el registro público siempre crea un usuario con rol Cliente. El rol no viaja en el cuerpo de la petición, lo fija el servidor: si viniera de afuera, cualquiera podría darse de alta como Administrador.'),

p('Y los dos caminos de fallo del login —email inexistente y contraseña incorrecta— devuelven el mismo mensaje. Distinguirlos permitiría averiguar qué direcciones están registradas probando emails.'),

// ===================================================== 7. CRUD
h1('7. Operaciones CRUD'),

p('No todas las entidades tienen las cuatro operaciones libres. Las restricciones son decisiones de diseño.'),

tabla(
  ['Entidad', 'Create', 'Read', 'Update', 'Delete'],
  [
    ['Producto', 'Sí', 'Sí', 'Sí, sin tocar el stock', 'Baja lógica'],
    ['Categoria', 'Sí', 'Sí', 'Sí', 'Físico, si no está en uso'],
    ['Proveedor', 'Sí', 'Sí', 'Sí', 'Baja lógica'],
    ['Usuario', 'Sí, rol Cliente', 'Sí', 'No', 'No'],
    ['Carrito', 'Automático', 'Sí', 'Sí', 'Se vacía, no se borra'],
    ['Pedido', 'Solo al confirmar', 'Sí', 'No', 'No'],
    ['MovimientoStock', 'Automático', 'Sí', 'No', 'No'],
  ],
  [1900, 1800, 1200, 2460, 2000]),

espacio(),

p('Las ausencias son deliberadas. Un pedido no se crea a mano: el único camino es confirmar un carrito. Y un pedido confirmado no se edita ni se borra, porque es un comprobante; lo único que puede cambiar es su estado. Los intentos de borrarlo devuelven el código 405, que significa que el recurso existe pero ese verbo no está permitido.'),

p('Los movimientos de stock tampoco se crean por la API: los genera el sistema cuando ocurre un hecho que mueve stock. Un endpoint para crearlos a mano permitiría escribir una historia que no pasó.'),
);

contenido.push(

// ===================================================== 8. ENDPOINTS
h1('8. Endpoints principales'),

p('La API expone 36 operaciones. Estas son las quince centrales. Todas cuelgan del prefijo /api e intercambian JSON.'),

pMix([['Base: ', true], ['http://localhost:8080']]),

h2('Productos'),

tabla(
  ['Verbo', 'Endpoint', 'Qué hace'],
  [
    ['GET', '/api/productos', 'Catálogo. Solo productos publicados'],
    ['GET', '/api/productos/{id}', 'Un producto por identificador'],
    ['POST', '/api/productos', 'Alta. Único momento en que se fija el stock'],
    ['PUT', '/api/productos/{id}', 'Modificación. El stock enviado se ignora'],
    ['DELETE', '/api/productos/{id}', 'Baja lógica'],
    ['GET', '/api/productos/stock', 'Stock por debajo de un umbral. Vista del admin'],
  ],
  [900, 3300, 5160]),

espacio(),

p('El catálogo acepta el parámetro opcional idCategoria para filtrar, y nunca incluye productos dados de baja ni agotados.'),

h2('Categorías y proveedores'),

tabla(
  ['Verbo', 'Endpoint', 'Qué hace'],
  [
    ['GET', '/api/categorias', 'Listado de categorías'],
    ['DELETE', '/api/categorias/{id}', 'Borrado físico. Rechazado si tiene productos'],
    ['GET', '/api/proveedores', 'Proveedores activos'],
  ],
  [900, 3300, 5160]),

espacio(),

p('El listado de proveedores acepta el parámetro incluirInactivos para ver también los dados de baja, que es lo que el administrador necesita para reactivar alguno.'),

h2('Usuarios y autenticación'),

tabla(
  ['Verbo', 'Endpoint', 'Qué hace'],
  [
    ['POST', '/api/usuarios', 'Registro. Siempre con rol Cliente'],
    ['POST', '/api/auth/login', 'Valida credenciales y devuelve el usuario'],
  ],
  [900, 3300, 5160]),

espacio(),

p('El login es POST y no GET aunque solo consulte, porque las credenciales viajan en el cuerpo de la petición. Con GET irían en la URL y quedarían registradas en el historial del navegador y en los registros de acceso del servidor.'),

h2('Carrito y pedidos'),

tabla(
  ['Verbo', 'Endpoint', 'Qué hace'],
  [
    ['GET', '/api/carrito/{idUsuario}', 'Carrito con sus líneas y el total'],
    ['POST', '/api/carrito/{idUsuario}/items', 'Agrega un producto, o suma si ya estaba'],
    ['POST', '/api/pedidos/usuario/{idUsuario}', 'Confirma la compra y genera el comprobante'],
    ['GET', '/api/pedidos/usuario/{idUsuario}', 'Historial de compras'],
  ],
  [900, 3900, 4560]),

espacio(),

p('Consultar el carrito de un usuario que nunca compró devuelve un carrito vacío sin crear ninguna fila: una consulta no debería tener efectos sobre los datos.'),

p('El identificador de usuario viaja en la ruta porque esta etapa no implementa sesiones ni tokens. El login devuelve el usuario y el cliente conserva su identificador. Cuando se incorpore autenticación con token, ese dato saldrá del token y desaparecerá de la URL.'),

h2('Ejemplo de petición y respuesta'),

p('Alta de un producto:'),

codigo('POST /api/productos'),
codigo('Content-Type: application/json'),
codigo(''),
codigo('{'),
codigo('  "nombre": "Yerba mate 1kg",'),
codigo('  "detalle": "Tradicional con palo",'),
codigo('  "precio": 4850.00,'),
codigo('  "stockActual": 40,'),
codigo('  "idCategoria": 1'),
codigo('}'),

espacio(),

p('Respuesta:'),

codigo('HTTP/1.1 201 Created'),
codigo('Location: /api/productos/19'),
codigo(''),
codigo('{'),
codigo('  "idProducto": 19,'),
codigo('  "nombre": "Yerba mate 1kg",'),
codigo('  "precio": 4850.00,'),
codigo('  "stockActual": 40,'),
codigo('  "disponible": true,'),
codigo('  "idCategoria": 1,'),
codigo('  "nombreCategoria": "Almacen"'),
codigo('}'),

espacio(),

// ===================================================== 9. VALIDACION Y ERRORES
h1('9. Validación y manejo de errores'),

h2('Validación de los datos de entrada'),

p('Las reglas de formato se declaran con anotaciones sobre los objetos de entrada, y se verifican antes de que el método del controller se ejecute. Si algo no cumple, la petición nunca llega a la capa de negocio.'),

codigo('public record UsuarioRegistroRequest('),
codigo(''),
codigo('    @NotBlank(message = "El email es obligatorio")'),
codigo('    @Email(message = "El email no tiene un formato valido")'),
codigo('    String email,'),
codigo(''),
codigo('    @Pattern(regexp = "\\\\d{10}",'),
codigo('        message = "El telefono debe tener 10 digitos, solo numeros")'),
codigo('    String telefono'),
codigo(') {}'),

espacio(),

p('Es importante distinguir dos tipos de validación. Las anotaciones verifican la forma del dato: que el email tenga arroba, que la cantidad sea al menos uno, que el precio entre en el rango de la columna. Las reglas de negocio —que haya stock, que el email no esté tomado, que el carrito no esté vacío— son otra cosa, porque necesitan consultar el estado del sistema, y viven en los servicios.'),

h2('Manejo de errores'),

p('Las excepciones del dominio no saben que existe HTTP. Una excepción de recurso no encontrado dice que un recurso no existe, y nada más; no menciona el código 404.'),

p('La traducción a códigos de estado ocurre en un único lugar: una clase anotada con @RestControllerAdvice que intercepta cualquier excepción que suba desde cualquier controller. Por eso ningún controller del proyecto tiene un bloque try/catch: escriben el camino exitoso y nada más.'),

p('Esa separación no es purismo. El menú de consola captura exactamente las mismas excepciones y las traduce a un mensaje en pantalla en lugar de a un código de estado. Si las excepciones cargaran un código HTTP adentro, la consola estaría arrastrando un concepto que no le sirve.'),

h2('Códigos de estado utilizados'),

tabla(
  ['Código', 'Significado', 'Ejemplo en el sistema'],
  [
    ['200', 'Operación exitosa', 'Consulta del catálogo'],
    ['201', 'Recurso creado', 'Alta de un producto'],
    ['204', 'Exitosa, sin contenido que devolver', 'Baja de una categoría'],
    ['400', 'La petición está mal formada', 'Falta un campo, JSON inválido'],
    ['401', 'No se acreditó la identidad', 'Contraseña incorrecta'],
    ['404', 'El recurso no existe', 'Producto inexistente'],
    ['405', 'El verbo no está permitido', 'Intento de borrar un pedido'],
    ['409', 'Choca con el estado actual', 'Sin stock, email ya registrado'],
    ['415', 'Formato de contenido no soportado', 'Cuerpo enviado como texto plano'],
    ['500', 'Error interno del servidor', 'Defecto del sistema'],
  ],
  [1100, 3400, 4860]),

espacio(),

p('La distinción entre 400 y 409 es la que más se usa. Un 400 significa que la petición está mal escrita y no se arregla reintentando: hay que corregir lo que se envía. Un 409 significa que la petición es correcta pero choca con cómo están las cosas en ese momento, y podría funcionar más tarde, por ejemplo si alguien repone stock.'),

h2('Formato uniforme'),

p('Todos los errores tienen la misma forma, para que un cliente pueda procesarlos sin averiguar primero de cuál se trata.'),

codigo('{'),
codigo('  "timestamp": "2026-09-24T10:15:30.123",'),
codigo('  "status": 400,'),
codigo('  "error": "Bad Request",'),
codigo('  "mensaje": "Hay errores de validacion en los datos enviados",'),
codigo('  "path": "/api/usuarios",'),
codigo('  "errores": {'),
codigo('    "email": "El email no tiene un formato valido",'),
codigo('    "telefono": "El telefono debe tener 10 digitos, solo numeros"'),
codigo('  }'),
codigo('}'),

espacio(),

p('El campo con el detalle por campo aparece solo cuando corresponde. Cuando el error no es de validación, la clave directamente no está en la respuesta en lugar de aparecer vacía.'),
);

contenido.push(

// ===================================================== 10. PRUEBAS
h1('10. Pruebas y puesta en marcha'),

h2('Pruebas automatizadas'),

p('El proyecto tiene 80 pruebas divididas en dos grupos.'),

tabla(
  ['Comando', 'Qué ejecuta', 'Requiere base de datos'],
  [
    ['mvn test', '16 pruebas unitarias', 'No'],
    ['mvn verify', '16 unitarias + 64 de integración', 'Sí'],
  ],
  [2200, 4300, 2860]),

espacio(),

p('Las unitarias verifican la conversión de entidades a objetos de transferencia y las reglas de validación, sin levantar el contexto del framework ni tocar la base. Las de integración levantan la aplicación completa y ejecutan peticiones reales contra MySQL; corren dentro de una transacción que se revierte al terminar, así que no dejan datos.'),

p('Algunas pruebas verifican comportamiento y no solo códigos de estado. Por ejemplo, una envía una modificación de producto con un stock de 99999 y comprueba que el valor siga siendo el original, demostrando que la regla de que el stock no se edita manualmente se cumple. Otra vende un producto a un precio, luego lo duplica, y verifica que el comprobante siga informando el precio original.'),

h2('Puesta en marcha'),

p('Requisitos: JDK 21, Maven y MySQL 8.'),

p('La base se crea ejecutando el script schema_almacen.sql, que genera las catorce tablas con sus claves y restricciones. La aplicación no crea ni modifica el esquema.'),

codigo('mysql -u root -p < schema_almacen.sql'),
codigo('./mvnw spring-boot:run -Dspring-boot.run.profiles=demo'),

espacio(),

p('El servidor queda escuchando en el puerto 8080. El perfil demo carga un almacén de ejemplo con dos usuarios, cinco categorías, dieciocho productos y cuatro proveedores, para poder probar el sistema sin cargar datos a mano.'),

h2('Configuración externalizada'),

p('Ningún parámetro de conexión está escrito en el código. El host, el puerto, el nombre de la base, las credenciales y los orígenes permitidos se leen de variables de entorno, con un valor por defecto pensado para ejecución local.'),

p('Eso responde a la condición de la consigna de que la solución no quede atada a una ejecución local: mover el servidor a otro equipo es cambiar variables, no recompilar.'),

h2('Documentación de la API'),

p('Con el servidor levantado, la documentación interactiva de todos los endpoints está publicada en http://localhost:8080/docs. Se genera automáticamente a partir de los controllers, de modo que se mantiene sincronizada con el código.'),

p('Además se entrega una colección de Postman con 62 peticiones organizadas en nueve carpetas, junto con su archivo de entorno. La primera carpeta contiene el ciclo completo del CRUD sobre productos, encadenado para ejecutarse de principio a fin, y la última reúne los casos de error con un ejemplo por cada código de estado.'),

// ===================================================== 11. CIERRE
h1('11. Cumplimiento de los requerimientos'),

tabla(
  ['Requerimiento', 'Cómo se cumple'],
  [
    ['1. Arquitectura por capas', 'model, repository, service, controller'],
    ['2. Persistencia SQL', 'MySQL 8 con JPA/Hibernate'],
    ['3. Modelado de entidades', '14 entidades, una por tabla'],
    ['4. Operaciones CRUD', 'Sobre todas las entidades del dominio'],
    ['5. Lógica de negocio', 'Nueve servicios con las reglas del dominio'],
    ['6. Exposición de endpoints', '36 operaciones REST bajo /api'],
    ['7. Manejo de solicitudes HTTP', 'Verbos y códigos de estado según su significado'],
    ['8. Validación de entrada', 'Bean Validation sobre los objetos de entrada'],
    ['9. Manejo de errores', 'Manejador global con formato uniforme'],
    ['10. Ejecución en localhost', 'Puerto 8080, configuración externalizada'],
    ['11. Documentación de endpoints', 'Swagger y colección de Postman'],
    ['12. Separación de responsabilidades', 'Cada capa con una única razón para cambiar'],
    ['13. Respuesta en tiempo real', 'Servidor activo atendiendo peticiones'],
  ],
  [3400, 5960]),

espacio(),

p('El sistema cumple los trece requerimientos mínimos establecidos para la Etapa 1. La demostración se realiza con el servidor levantado, ejecutando peticiones reales desde Postman.'),
);

// ------------------------------------------------------------- DOCUMENTO
const doc = new Document({
  creator: 'Proyecto Changuito',
  title: 'Documentación de proyecto Changuito',
  description: 'Documentación técnica del back-end - TPO Aplicaciones Interactivas',
  styles: {
    default: {
      document: { run: { font: FUENTE, size: TAM, color: NEGRO } },
    },
  },
  numbering: {
    config: [{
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
    }],
  },
  sections: [{
    properties: {
      page: {
        size: { width: 12240, height: 15840 },   // US Letter
        margin: { top: 1440, right: 1440, bottom: 1440, left: 1440 },
      },
    },
    children: [...portada, ...contenido],
  }],
});

Packer.toBuffer(doc).then((buffer) => {
  fs.writeFileSync('Documentacion_Changuito.docx', buffer);
  console.log('Documentacion_Changuito.docx generado');
});
