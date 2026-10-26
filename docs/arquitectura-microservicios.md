# Refactor a microservicios — MVP Our Sour (DSY1105)

Versión del 13 de octubre de 2026. Complementa la guía de arquitectura del MVP y reemplaza sus secciones de backend (ver la primera tabla).

El backend pasa de un servicio Spring Boot a cuatro procesos —`api-gateway`, `auth-service`, `catalog-service` y `order-service`— con una base de datos por servicio y comunicación síncrona vía OpenFeign. La app Android no cambia una sola línea de su capa de red: sigue apuntando a un único host, el gateway, y el catálogo de endpoints `/api/v1/...` queda intacto.

## Qué cambia y qué no

El refactor toca la mitad backend de la guía maestra y deja intacta la mitad Android. De las 24 secciones del documento original, 8 se reemplazan, 5 se ajustan y 11 siguen válidas sin tocar una palabra.

| Sección de la guía maestra | Qué pasa con ella |
| --- | --- |
| Supuestos y decisiones fijadas | **Se ajusta.** La fila "monolito o microservicios" se invierte; se agregan cuatro supuestos nuevos que antes no existían |
| Requisitos funcionales (RF-01 a RF-19) | **Intacta.** Ningún requisito funcional cambia: cambia dónde vive su implementación, no qué hace |
| Requisitos no funcionales | **Se ajusta.** RNF-02 se precisa, y entran dos RNF nuevos sobre arranque independiente y resiliencia entre servicios |
| Modelo de datos (diagrama entidad-relación) | **Se reemplaza.** Un diagrama por servicio, no uno global |
| Diccionario de datos | **Se ajusta.** Mismas columnas, tres dueños distintos; desaparecen las claves foráneas que cruzan servicios |
| Reglas de negocio en los datos | **Se ajusta.** La validación de stock deja de ser una consulta local y pasa a ser una llamada remota |
| Ciclo de vida del pedido | **Intacta.** Los cinco estados y sus transiciones viven enteros dentro de `order-service` |
| Script de datos semilla | **Se reemplaza.** Tres scripts independientes, con el orden de carga entre ellos como nueva restricción |
| Backend: paquetes y responsabilidades | **Se reemplaza.** Cuatro estructuras de paquetes, una por proceso |
| Catálogo de endpoints REST | **Intacta en las rutas.** Las 29 rutas `/api/v1/...` no cambian; cambia qué proceso las sirve detrás del gateway |
| Flujo de autenticación JWT | **Se reemplaza.** El filtro deja de ser único: el gateway valida y los servicios confían o revalidan |
| El algoritmo de match | **Intacta.** Vive completa dentro de `catalog-service`, que es la razón por la que el corte funcional cae donde cae |
| Frontend: capas y paquetes | **Intacta.** |
| Mapa de navegación, pantallas Compose, Room, Retrofit | **Intactas.** Las cuatro secciones Android no cambian |
| Matriz de trazabilidad | **Se ajusta.** Una columna nueva: el servicio dueño de cada caso de uso |
| Secuencia de construcción por sprint | **Se reemplaza.** |
| Tablero en GitHub Projects | **Se ajusta.** Dos etiquetas nuevas por servicio |
| Matriz de división del trabajo | **Se reemplaza.** |
| Flujo de trabajo en Git | **Intacta.** |
| Estrategia de pruebas | **Se ajusta.** Entra un nivel nuevo: las pruebas del cliente Feign |
| Despliegue y entrega | **Se reemplaza.** Levantar un proceso no es lo mismo que levantar cinco |
| Informe y defensa | **Se ajusta.** Una sección nueva de justificación arquitectónica |

### Lo que esto cuesta, dicho una sola vez

La guía maestra recomendaba monolito por una razón que sigue siendo cierta: con dos desarrolladores y un semestre, la infraestructura de microservicios consume tiempo que no va al producto. Si el anexo lo exige en su punto 4, se hace, y este documento lo hace bien. Pero conviene entrar con el número a la vista.

Mi estimación, y es una estimación mía sin medición detrás, es que el esfuerzo de backend sube aproximadamente entre un 30% y un 40%: tres `pom.xml` en vez de uno, tres configuraciones de Spring Security, tres scripts de semilla, el gateway, los clientes Feign, y el costo diario de levantar cuatro procesos para probar un cambio. No puedo darte un número verificable; trátalo como orden de magnitud para planificar, no como dato.

Lo que compensa: la nota. Si la rúbrica evalúa el alcance tecnológico del anexo, un monolito bien hecho que no cumple el punto 4 vale menos que cuatro servicios modestos que sí lo cumplen. Esa es la razón del cambio, y conviene que sea la razón que declaren en el informe.

## Arquitectura objetivo

```mermaid
flowchart TB
    app["App Android (Compose)<br/>Retrofit · un solo BASE_URL"]
    eureka["eureka-server :8761<br/>(opcional, por confirmar)"]
    gw["api-gateway :8080<br/>enruta /api/v1/** · valida JWT · 401 con ApiError"]
    auth["auth-service :8081<br/>login, registro, roles, JWT"]
    cat["catalog-service :8082<br/>recetas, productos, match, métricas"]
    ord["order-service :8083<br/>carrito, pedidos, estados"]
    dba[("oursour_auth")]
    dbc[("oursour_catalog")]
    dbo[("oursour_order")]
    app --> gw
    eureka -.-> gw
    gw --> auth
    gw --> cat
    gw --> ord
    ord -- "Feign: stock y precio" --> cat
    auth --- dba
    cat --- dbc
    ord --- dbo
```

Todas las flechas bajan salvo una: la de Feign, la única comunicación horizontal del sistema, que lleva el stock y el precio desde `catalog-service` hacia `order-service`. Cada servicio toca su propia base y ninguna otra. El `eureka-server` va con borde punteado porque depende de una de las tres preguntas marcadas **Confirmar**: sin él, el gateway enruta a URL fijas y el sistema queda en cuatro procesos.

## Los cuatro servicios y sus límites

El corte no es por capa técnica sino por agregado de negocio: cada servicio posee sus datos y nadie más los lee directamente. `catalog-service` es el más pesado de los tres porque el algoritmo de match necesita `receta`, `receta_ingrediente`, `ingrediente` y `producto` en la misma transacción, y partirlo convertiría una consulta SQL en cuatro llamadas de red.

| Servicio | Puerto sugerido | Responsabilidad | Tablas que posee | Casos de uso |
| --- | --- | --- | --- | --- |
| `api-gateway` | 8080 | Punto de entrada único. Enrutamiento inverso por prefijo de ruta, validación de firma y expiración del JWT, traducción de errores de red a `ApiError` | Ninguna | Ninguno directamente |
| `auth-service` | 8081 | Registro, login, emisión del JWT, usuarios y roles | `usuario`, `rol`, `usuario_rol` | CU-01, CU-02, CU-03 |
| `catalog-service` | 8082 | Ingredientes, recetas, catálogo de productos, **algoritmo de match** y métricas de búsqueda | `ingrediente`, `receta`, `receta_ingrediente`, `producto`, `consulta_ingrediente` | CU-04, CU-06, CU-07, CU-08, CU-14, CU-15, CU-17, CU-18, CU-19 |
| `order-service` | 8083 | Carrito en estado `ABIERTO`, pedidos, transiciones de estado y recálculo del total | `pedido`, `item_pedido` | CU-09, CU-10, CU-11, CU-12, CU-13, CU-16 |

CU-05, la gestión de ingredientes frecuentes, no aparece en la tabla porque vive entero en Room, dentro del dispositivo. Es el único caso de uso que no toca el backend, y sigue siendo la evidencia más directa de RNF-04 en la demo.

### Por qué el corte cae ahí y no en otro lado

Tres cortes alternativos se consideraron y se descartaron:

1. **Separar `recipe-service` de `product-service`.** Es el corte que un libro de DDD defendería: son dos agregados distintos. El problema es el paso 6 del algoritmo de match, que para cada ingrediente faltante busca un producto activo con ese `ingrediente_id`. Con los dos agregados juntos es un `JOIN`; separados es una llamada Feign dentro de un bucle, que es exactamente el N+1 pero por la red. Tres servicios funcionales es lo que pide el anexo y lo que el algoritmo tolera.
2. **Un `metrics-service` aparte.** `consulta_ingrediente` se escribe desde el match y se lee desde el panel del administrador. Separarlo agrega un cuarto servicio de dominio para dos endpoints de lectura, y obliga a que el match haga una llamada remota en cada consulta solo para registrar una traza. Las métricas se quedan en `catalog-service`, que es quien genera el dato.
3. **Un `user-service` separado de `auth-service`.** Son la misma tabla. No hay nada que separar.

### La frontera que más va a doler

`order-service` necesita saber el precio y el stock de un producto que vive en `catalog-service`. Es la única dependencia síncrona del sistema, y es la que hay que diseñar con cuidado: está desarrollada en la sección de OpenFeign. Las otras dos fronteras no generan tráfico entre servicios, porque la identidad del usuario viaja dentro del token y nadie necesita consultarla.

## Supuestos nuevos y decisiones a confirmar

La decisión de microservicios abre nueve puntos que el anexo no define. Tres conviene confirmarlas con el docente antes del Sprint 1, porque cambiarlas después obliga a tocar los cuatro proyectos a la vez.

| Punto abierto | Qué fijé | Por qué, y el riesgo |
| --- | --- | --- |
| Monolito o microservicios | **Cuatro procesos**: tres de dominio más el gateway | Invierte la decisión de la guía maestra. El anexo lo exige en su punto 4 y la rúbrica probablemente lo evalúa |
| Cuántos servicios de dominio | Tres: auth, catalog, order | Es el mínimo que demuestra descomposición real sin partir el algoritmo de match. **Confirmar**: si el docente exige un número distinto, el candidato a dividirse es `catalog-service` en recetas y productos, y eso encarece el match |
| Una instancia MySQL o varias | Una instancia, **tres esquemas separados** (`oursour_auth`, `oursour_catalog`, `oursour_order`), un usuario MySQL por esquema sin permisos sobre los otros | Database-per-service es una regla de acoplamiento, no de infraestructura. Separar esquemas ya impide el `JOIN` entre servicios, que es lo que importa. Tres instancias en un notebook de estudiante es ceremonia sin beneficio, y conviene decirlo así en la defensa |
| Descubrimiento de servicios | **Eureka** como servidor de registro, más `lb://` en las rutas del gateway | El anexo no lo pide, pero es lo que un docente espera ver en una arquitectura Spring Cloud. **Confirmar**: si no lo exige, el enrutamiento estático por URL ahorra un proceso y una dependencia. La sección del gateway desarrolla las dos vías |
| Validación del JWT | **Doble**: el gateway rechaza lo obviamente inválido, y cada servicio vuelve a validar firma y expiración | Un servicio que confía ciegamente en una cabecera es vulnerable si alguien lo llama directo en el puerto 8082. Cuesta una clase de configuración repetida tres veces. Desarrollado en la sección de identidad |
| Comunicación entre servicios | **Solo síncrona**, OpenFeign sobre HTTP. Sin colas, sin eventos | El MVP no tiene ningún caso que justifique mensajería asíncrona: no se descuenta stock, no hay notificaciones. Agregar RabbitMQ o Kafka sería infraestructura que no resuelve ningún requisito |
| Tolerancia a fallos | **Ninguna librería de resiliencia** en el MVP. Si `catalog-service` no responde, `order-service` devuelve 503 con un `ApiError` claro | **Confirmar**: si la rúbrica evalúa patrones de resiliencia, un circuit breaker con Resilience4j sobre el cliente Feign es la adición natural y cabe en una tarjeta. Sin esa exigencia, es trabajo que no se demuestra en la demo |
| Repositorio | **Monorepo** con cuatro carpetas de backend y una de Android | Un solo historial de Git, un solo tablero, un solo informe. Multi-repo con dos personas fragmenta la trazabilidad que la rúbrica evalúa |
| Configuración centralizada | **No.** Cada servicio con su `application.properties` local | Spring Cloud Config agrega un sexto proceso para administrar archivos que caben en una pantalla. Fuera del alcance |

Fuera del alcance del refactor, además de lo que ya estaba fuera del MVP: trazabilidad distribuida (Sleuth, Zipkin), agregación de logs, API Composition o patrón CQRS, y despliegue en contenedores orquestados.

No tengo forma de verificar aquí la rúbrica de DSY1105 ni el texto exacto del punto 4 del anexo. Las tres filas marcadas **Confirmar** son las que cambian la arquitectura si la respuesta no es la que supuse.

## Modelo de datos: una base por servicio

Las diez tablas del modelo original se reparten en tres esquemas MySQL independientes, y de las nueve relaciones del diagrama entidad-relación original, **seis sobreviven como claves foráneas reales y tres desaparecen** porque cruzan una frontera de servicio.

| Esquema | Tablas | Claves foráneas que sobreviven | Dueño |
| --- | --- | --- | --- |
| `oursour_auth` | `rol`, `usuario`, `usuario_rol` | `usuario_rol` → `usuario` (CASCADE), `usuario_rol` → `rol` (RESTRICT) | `auth-service` |
| `oursour_catalog` | `ingrediente`, `receta`, `receta_ingrediente`, `producto`, `consulta_ingrediente` | `receta.producto_id` → `producto` (SET NULL), `receta_ingrediente` → `receta` (CASCADE), `receta_ingrediente` → `ingrediente` (RESTRICT), `producto.ingrediente_id` → `ingrediente` (SET NULL), `consulta_ingrediente.ingrediente_id` → `ingrediente` (RESTRICT) | `catalog-service` |
| `oursour_order` | `pedido`, `item_pedido` | `item_pedido` → `pedido` (CASCADE) | `order-service` |

Las dos columnas que hacían el trabajo real del modelo original, `receta_ingrediente.opcional` y `producto.ingrediente_id`, caen **las dos dentro de `catalog-service`**. Esa es la confirmación de que el corte funcional está bien puesto: el algoritmo de match no cruza ninguna frontera de red.

### Reglas de aislamiento

Tres reglas, y la tercera es la que la gente olvida:

1. **Un usuario MySQL por servicio**, con permisos solo sobre su esquema. No es paranoia: es lo que impide que alguien resuelva un apuro del Sprint 3 con un `JOIN` entre `oursour_order.pedido` y `oursour_auth.usuario`, que compila, funciona en la demo, y destruye la arquitectura que están defendiendo.
2. **Un juego de migraciones Flyway por servicio**, cada uno con su propia tabla de historial dentro de su esquema. Verifica contra la documentación de tu versión de Spring Boot cómo se configura el esquema destino de Flyway, porque esas propiedades han cambiado entre versiones mayores y no puedo confirmarte la forma vigente.
3. **Ninguna entidad JPA cruza servicios.** `order-service` no tiene una clase `Producto` ni una clase `Usuario`. Tiene un `Long usuarioId` y un `Integer productoId`, que son identificadores opacos. Si en algún momento alguien escribe `@ManyToOne` hacia una entidad de otro servicio, el refactor ya falló.

### Las tres claves foráneas que mueren

| Relación original | Qué garantizaba | Qué la reemplaza |
| --- | --- | --- |
| `pedido.usuario_id` → `usuario` (RESTRICT) | Que no se borre un usuario con pedidos | `BIGINT UNSIGNED NOT NULL` sin FK, con índice propio. La garantía pasa a depender de que `auth-service` nunca haga `DELETE`, solo `activo = false` |
| `item_pedido.producto_id` → `producto` (RESTRICT) | Que no se borre un producto con historial de ventas | `INT UNSIGNED NOT NULL` sin FK, con índice propio. Depende de que `catalog-service` solo haga baja lógica |
| `consulta_ingrediente.usuario_id` → `usuario` | Integridad de la traza de métricas | `BIGINT UNSIGNED NULL` sin FK. Es la que menos duele: la métrica es agregada y el anexo pide no guardar datos personales |

**La regla "nada se borra físico" deja de ser una comodidad y pasa a ser una invariante que sostiene la integridad del sistema.** En el monolito, un `DELETE` sobre `producto` fallaba contra la clave foránea y el error era inmediato y evidente. Ahora pasa en silencio y lo que queda es un `item_pedido` apuntando a un `producto_id` que ya no existe. Esa es la deuda que se paga por database-per-service, y la forma de pagarla es la replicación de datos de la sección siguiente.

### El seed, ahora en tres archivos

Los IDs explícitos dejan de ser una recomendación y pasan a ser obligatorios. `oursour_order.pedido.usuario_id` tiene que coincidir con un `id` real de `oursour_auth.usuario`, y `item_pedido.producto_id` con uno de `oursour_catalog.producto`, pero **ninguna base puede verificarlo**. Si dejan que `AUTO_INCREMENT` asigne los IDs, el seed de pedidos apunta a usuarios que no existen y el historial aparece vacío en la demo sin que nada falle.

| Archivo | Esquema | Orden interno de inserción | Depende de |
| --- | --- | --- | --- |
| `auth/V2__seed.sql` | `oursour_auth` | `rol` → `usuario` → `usuario_rol` | Nada |
| `catalog/V2__seed.sql` | `oursour_catalog` | `ingrediente` → `producto` → `receta` → `receta_ingrediente` | Nada |
| `order/V2__seed.sql` | `oursour_order` | `pedido` → `item_pedido` | **IDs fijos** de los otros dos seeds |

Pongan en un comentario al inicio del seed de `order` qué IDs de usuario y de producto está asumiendo, y de qué archivo salen. Es la única documentación que impide que un cambio en el seed de catálogo rompa el historial sin que nadie se entere.

## Las fronteras sin clave foránea y la replicación de datos

Sin `JOIN` entre servicios, la pantalla "Mis pedidos" tendría que pedirle a `catalog-service` el nombre de cada producto de cada ítem de cada pedido: un N+1 por la red, con diez pedidos de tres ítems son treinta llamadas HTTP para dibujar una lista. La solución es copiar el dato al momento de la compra, y resulta que **la guía maestra ya lo hacía con el precio**.

La columna `item_pedido.precio_unitario` siempre fue una copia, no una lectura de `producto`. En el monolito era una decisión de negocio opcional; en microservicios es estructural. El cambio es extenderla al resto de lo que la pantalla necesita.

### Qué se replica, y en qué columna

| Dato | Origen | Dónde se copia | Cuándo | Si el origen cambia después |
| --- | --- | --- | --- | --- |
| `precio_unitario` DECIMAL(10,2) | `catalog.producto.precio_unitario` | `item_pedido` | Al agregar el ítem al carrito | El pedido conserva el precio pactado. **Correcto por diseño** |
| `nombre_producto` VARCHAR(120) | `catalog.producto.nombre` | `item_pedido` | Al agregar el ítem al carrito | El historial muestra el nombre que el cliente vio al comprar. **Correcto por diseño** |
| `sku` VARCHAR(30) | `catalog.producto.sku` | `item_pedido` | Al agregar el ítem al carrito | Igual. Sirve además para rastrear el producto si el `id` se pierde |
| `usuario_email` VARCHAR(120) | `auth.usuario.email` | `pedido` | Al crear el carrito | El panel del administrador muestra el correo del momento. Ver la nota de abajo |
| **`stock_simulado`** | `catalog.producto.stock_simulado` | **En ninguna parte** | Nunca | Se consulta en vivo por Feign. Un stock replicado quedaría obsoleto en minutos y validaría contra un dato viejo |

La regla que separa las dos mitades de la tabla: **se replica lo que debe quedar congelado, se consulta lo que debe estar fresco.** Un precio pactado no cambia; un stock disponible sí. Si les preguntan en la defensa por qué el precio se copia y el stock no, esa es la frase.

### La columna `usuario_email` y su alternativa

Es la única replicación discutible de las cuatro. El panel del administrador (CU-16) lista pedidos y necesita decir de quién es cada uno. Tres caminos:

1. **Copiar el correo en `pedido` al crear el carrito** (lo que recomiendo). Cero llamadas remotas en la pantalla más consultada del panel.
2. **Una llamada Feign a `auth-service` por página de pedidos**, pidiendo los datos de una lista de IDs de una sola vez. Evita duplicar el dato, pero obliga a exponer un endpoint interno de usuarios en `auth-service` y agrega una dependencia síncrona nueva que hoy no existe.
3. **Mostrar solo el `usuarioId`.** Es lo más puro y lo menos usable: un administrador mirando una lista de números.

Una nota de honestidad para el informe: duplicar un correo entre dos bases es exactamente el tipo de cosa que la Ley 21.719 vuelve incómoda en un sistema real, porque multiplica los lugares donde hay que borrarlo si el titular lo pide. En este MVP los datos son ficticios y el anexo lo permite, pero declararlo como limitación conocida vale más que esperar a que lo pregunten.

### Consistencia eventual: la que no hay

Sin eventos ni mensajería, **los datos replicados son fotografías que nunca se actualizan**. Si el administrador renombra un producto, los pedidos viejos siguen mostrando el nombre antiguo. Eso es correcto para un pedido y sería incorrecto para casi cualquier otra cosa.

La pregunta de la defensa va a ser: ¿y si hubiera que propagar un cambio? La respuesta honesta es que ahí entraría un bus de eventos con un patrón de publicación y suscripción, que el MVP no necesita porque ningún dato replicado requiere mantenerse al día. Nombrar el patrón que descartaron y por qué demuestra más criterio que haberlo implementado sin necesidad.

## Comunicación síncrona con OpenFeign

Hay **un solo arco de dependencia en todo el sistema**: `order-service` llama a `catalog-service`. `catalog-service` no llama a nadie, `auth-service` no llama a nadie, y nadie llama hacia atrás. Es un grafo dirigido sin ciclos, y conviene decirlo exactamente así en la defensa, porque un ciclo entre servicios es el defecto de diseño que un docente busca primero.

### Los tres momentos en que `order-service` necesita a `catalog-service`

| Operación | Qué necesita saber | Por qué no puede resolverlo solo |
| --- | --- | --- |
| `POST /carrito/items` | Que el producto exista, esté activo, su precio, nombre y SKU actuales, y que `stock_simulado` alcance | Los cuatro datos viven en `oursour_catalog` y no hay `JOIN` posible |
| `PUT /carrito/items/{itemId}` | Que el stock alcance para la **nueva** cantidad | Igual. El precio ya está congelado en el ítem y no se vuelve a pedir |
| `POST /carrito/confirmar` | Que todos los productos del carrito sigan activos y con stock suficiente | Un carrito puede quedar abierto días; el catálogo pudo cambiar |

### El endpoint interno de `catalog-service`

No reutilicen `GET /api/v1/productos/{id}`. Ese endpoint sirve a la app Android y devuelve lo que la pantalla necesita; si `order-service` lo consume, cualquier cambio pensado para la UI rompe el carrito. Expongan un endpoint propio, pensado para máquinas:

`GET /api/v1/internal/productos?ids=3,7,12` → lista de `ProductoSnapshot` con `id`, `sku`, `nombre`, `precioUnitario`, `stockSimulado`, `activo`.

Tres decisiones dentro de esa línea:

1. **Es por lotes, no por ID individual.** Confirmar un carrito de cinco ítems es **una** llamada HTTP, no cinco. Con un endpoint por ID, el bucle del `PedidoService` se convierte en un N+1 por la red, que es el mismo error del que la guía maestra advierte para JPA, cometido una capa más arriba.
2. **Devuelve `activo` en vez de omitir los inactivos.** `order-service` necesita distinguir "el producto no existe" de "el producto fue dado de baja", porque son dos mensajes distintos para el usuario.
3. **Vive bajo `/api/v1/internal/`, y el gateway no enruta ese prefijo.** Es accesible solo desde la red interna, por el puerto 8082 directo. La app Android nunca lo ve.

### El DTO se duplica, y está bien

`order-service` define su propio `record ProductoSnapshotResponse(...)` con exactamente esos seis campos. No lo comparte con `catalog-service` a través de una librería común.

Parece desperdicio y es lo correcto. Un módulo compartido de DTO de dominio vuelve a acoplar los dos servicios en tiempo de compilación: cambiar un campo en `catalog-service` obliga a recompilar `order-service`, que es exactamente el acoplamiento que la arquitectura existe para romper. La librería común, si la hacen, se limita a lo transversal y técnico: `ApiError`, las constantes de los nombres de las cabeceras, y la clase que valida el JWT. Nunca modelos de dominio ajenos.

### Cómo se arma el cliente

Una interfaz anotada con `@FeignClient` dentro de `order-service`, en un paquete `client`, apuntando al nombre registrado del servicio (`catalog-service`) cuando usan Eureka, o a una URL configurable cuando usan enrutamiento estático. La aplicación la habilita con `@EnableFeignClients`.

Por encima de eso van tres piezas que la documentación suele tratar como opcionales y no lo son:

- **Un `RequestInterceptor`** que copie la cabecera `Authorization` de la petición entrante hacia la petición saliente. Sin él, `catalog-service` recibe una llamada anónima y responde 401, y van a perder una tarde buscando el error en `PedidoService`. Está desarrollado en la sección de identidad.
- **Un `ErrorDecoder`** que traduzca la respuesta de `catalog-service` a una excepción propia de `order-service`. Sin él, un 404 del otro servicio llega como una excepción genérica de Feign y termina en un 500 hacia la app.
- **Tiempos de espera explícitos** de conexión y de lectura. Los valores por omisión varían entre versiones y pueden ser largos; un `catalog-service` caído sin tiempo de espera deja la petición colgada hasta que el servidor de la app la corte. Verifica los nombres exactos de esas propiedades en la documentación de la versión de Spring Cloud OpenFeign que fijen, porque no puedo confirmarte la forma vigente.

### Traducción de errores en la frontera

| Qué devuelve `catalog-service` | Qué devuelve `order-service` a la app | Código interno de `ApiError` |
| --- | --- | --- |
| 200 con `activo = false` | 409 | `PRODUCTO_INACTIVO` |
| 200 con `stockSimulado` insuficiente | 409 | `STOCK_INSUFICIENTE` |
| 404 (el ID no existe) | 404 | `NO_ENCONTRADO` |
| 401 (la cabecera no se propagó) | 500 | `ERROR_INTERNO`. Es un defecto suyo, no del usuario: nunca lo disfracen de 401 hacia la app |
| Sin respuesta, o tiempo de espera agotado | 503 | `CATALOGO_NO_DISPONIBLE` |

El 409 del carrito que la guía maestra ya distinguía con un código interno ahora tiene **tres** casos en vez de dos, y la app Android necesita los tres mensajes. Es el único cambio de contrato que el refactor le impone al frontend, y es aditivo: un código nuevo en un campo que ya existía.

### No hay transacción distribuida, y esa es la mejor noticia del refactor

Confirmar un pedido parece el caso clásico que exigiría un Saga o un patrón de compensación. **No lo es, porque el MVP no descuenta stock.** La secuencia completa de `POST /carrito/confirmar` es:

1. `order-service` abre una transacción local sobre `oursour_order`.
2. Llama a `catalog-service` con los IDs de los ítems del carrito. Es una lectura: no modifica nada del otro lado.
3. Si algún producto está inactivo o sin stock, aborta y devuelve 409. Nada cambió en ninguna de las dos bases.
4. Si todo está bien, cambia `pedido.estado` a `SOLICITADO`, actualiza `actualizado_en` y confirma la transacción local.

Una sola base escribe, y escribe dentro de una transacción local de MySQL. No hay dos fases, no hay compensación, no hay rollback remoto.

**La limitación que esto deja, y conviene declararla antes de que la pregunten:** entre el paso 2 y el paso 4 hay una ventana de milisegundos en que otro usuario podría agotar el stock. En un sistema real eso se cierra con una reserva en `catalog-service` y una compensación si el pedido no se confirma. En este MVP la ventana se acepta porque el stock no se descuenta: ningún pedido consume el stock de otro.

Si el docente responde que sí quiere ver descuento real de stock —una de las tres filas marcadas **Confirmar**—, esta sección cambia por completo: aparece un endpoint de reserva en `catalog-service`, bloqueo optimista con `@Version` sobre `Producto`, y una compensación de liberación si la confirmación falla. Es un sprint entero de trabajo, y es la razón por la que esa pregunta se hace antes del Sprint 1 y no durante el Sprint 3.

## Identidad del usuario entre servicios

```mermaid
sequenceDiagram
    participant App as App Android
    participant GW as api-gateway
    participant OS as order-service
    participant CS as catalog-service
    App->>GW: Authorization: Bearer <token>
    alt sin token o token inválido
        GW-->>App: 401 con ApiError
    else token válido
        GW->>OS: misma cabecera, sin modificar
        OS->>OS: revalida firma y lee el claim uid
        OS->>CS: misma cabecera vía Feign (RequestInterceptor)
        CS->>CS: revalida de nuevo
        CS-->>OS: ProductoSnapshot
        OS-->>GW: respuesta
        GW-->>App: respuesta
    end
```

El token se emite una vez en `auth-service` y recorre los tres saltos sin que nadie lo modifique. Cada servicio que lo recibe lo vuelve a validar por su cuenta.

### El cambio al contrato del JWT: el claim `uid`

Este es el ajuste que el refactor obliga y que es fácil pasar por alto. En el monolito, `PedidoService` tenía acceso a la entidad `Usuario` completa. Ahora `order-service` necesita un `usuarioId` numérico para escribir en `pedido.usuario_id`, y **no tiene ninguna tabla de usuarios**.

Si el token solo lleva el correo, `order-service` tendría que preguntarle a `auth-service` quién es ese correo en **cada petición al carrito**: un salto de red extra en la operación más frecuente de la app, y una segunda dependencia síncrona que hoy no existe.

La solución es que `auth-service` incluya tres claims al emitir: `uid` (el `id` numérico del usuario), `email` y `roles`. Con eso, `order-service` y `catalog-service` leen la identidad del token sin preguntarle a nadie, y el grafo de dependencias se queda con un solo arco.

**Agreguen `uid` al contrato del JWT en el Sprint 1.** Descubrirlo en el Sprint 3, con el carrito a medio construir, significa volver a tocar `auth-service` y reemitir todos los tokens de prueba.

### Propagar la cabecera, o inyectar claims: la decisión

Hay dos formas de que la identidad llegue al servicio interno, y conviene elegir una a conciencia.

|  | Propagar `Authorization` (recomendado) | Inyectar claims como cabeceras |
| --- | --- | --- |
| Qué viaja | El JWT completo, sin tocar | `X-User-Id`, `X-User-Roles`, puestas por el gateway, que descarta el token |
| Quién verifica | El gateway **y** cada servicio | Solo el gateway |
| A favor | Cada servicio es seguro por sí mismo. Llamar al 8082 directo sin token devuelve 401 | Los servicios internos no necesitan ninguna librería de JWT ni la clave secreta |
| En contra | La clave secreta vive en cuatro procesos. Se valida tres veces la misma firma | **Cualquiera que alcance el puerto 8082 puede falsificar `X-User-Id` y entrar como administrador.** Solo es seguro si la red interna está realmente aislada, que en un notebook de estudiante no lo está |
| Trabajo extra | Una clase de validación repetida, o el módulo `oursour-common` | Ninguno |

**Recomiendo propagar.** La inyección de claims es un patrón legítimo en producción, donde los servicios internos viven en una red privada a la que nadie llega desde afuera. En un MVP que corre en `localhost` con cuatro puertos abiertos, deja un agujero que un docente puede abrir con un `curl` en la defensa. El costo de propagar es repetir una clase; el costo de inyectar es no poder defender la seguridad del sistema.

Si eligen inyectar de todos modos, el gateway debe **borrar** cualquier `X-User-Id` que venga de afuera antes de poner la suya. Un atacante que manda esa cabecera a mano y el gateway que la deja pasar es el fallo clásico de ese patrón.

### El `RequestInterceptor` de Feign: tres líneas que cuestan una tarde

Feign **no propaga cabeceras por su cuenta**. Una llamada de `order-service` a `catalog-service` sale sin `Authorization` salvo que ustedes la pongan, y `catalog-service` responde 401 a una petición que el usuario sí había autenticado.

La pieza es un `RequestInterceptor` registrado en `FeignConfig` que lee la cabecera de la petición entrante y la copia en la saliente. Verifica su firma exacta y cómo se accede a la petición en curso en la documentación de la versión de Spring Cloud OpenFeign que fijen, porque no puedo confirmarte la forma vigente.

Y pónganlo en la lista de los casos que no pueden fallar, porque el síntoma es engañoso: un **500 al agregar al carrito**, con el 401 escondido en el log del otro servicio. Sin una prueba que lo cubra, se busca en `PedidoService`, que está bien.

### Por qué cada servicio revalida

Tres razones, en orden de peso:

1. **Nadie alcanza el 8082 solo a través del gateway.** En desarrollo los cuatro puertos están abiertos en la misma máquina. Un servicio que confía en que la petición pasó por el gateway confía en algo que nadie está garantizando.
2. **La defensa oral.** "¿Qué pasa si llamo directo al puerto del servicio?" es una pregunta probable, y con validación doble la respuesta es un 401 que pueden mostrar en vivo.
3. **Cuesta poco.** Es una clase de filtro reutilizada tres veces, y el gateway ya rechazó el grueso de las peticiones inválidas antes de que lleguen.

### Dónde vive cada código, ahora que hay cuatro procesos

| Código | Quién lo emite | Qué significa |
| --- | --- | --- |
| **401** | El `api-gateway` | No hay token, o no sirve. La petición no llegó a ningún servicio de dominio |
| **401** desde un servicio | `auth`, `catalog` u `order` | Alguien llamó al puerto directo sin token. En uso normal no debería ocurrir |
| **403** | El servicio de destino | El token es válido y le falta el rol. El gateway ya lo dejó pasar |
| **500** con un 401 en el log de otro servicio | `order-service` | La cabecera no se propagó por Feign. Es un defecto suyo, no del usuario |

La regla de la guía maestra sigue valiendo y ahora es más fácil de verificar: **si les llega un 403 sin haber mandado token, el filtro del gateway está mal armado.**

## El API Gateway: rutas y descubrimiento de servicios

Nueve reglas de enrutamiento cubren las 29 rutas del catálogo original. Ninguna ruta de la app Android cambia: el gateway escucha en `/api/v1/**` y reparte por prefijo.

| Predicado de ruta | Destino | Acceso | Nota |
| --- | --- | --- | --- |
| `/api/v1/auth/registro`, `/api/v1/auth/login` | `auth-service` | **Público** | El filtro global los deja pasar sin token |
| `/api/v1/auth/me` | `auth-service` | Autenticado | Misma ruta base, acceso distinto. Ver la trampa de abajo |
| `/api/v1/admin/metricas/**` | `catalog-service` | ADMIN | **Antes** que cualquier regla genérica de `/admin/` |
| `/api/v1/admin/pedidos/**` | `order-service` | ADMIN | El prefijo `/admin/` se parte entre dos servicios |
| `/api/v1/ingredientes/**` | `catalog-service` | Autenticado y ADMIN |  |
| `/api/v1/recetas/**` | `catalog-service` | Autenticado y ADMIN | Incluye `POST /recetas/match` |
| `/api/v1/productos/**` | `catalog-service` | Autenticado y ADMIN |  |
| `/api/v1/carrito/**` | `order-service` | Autenticado |  |
| `/api/v1/pedidos/**` | `order-service` | Autenticado |  |
| `/api/v1/internal/**` | **Ninguno** | — | Sin ruta declarada: el gateway responde 404. Es la barrera que mantiene el endpoint de Feign fuera de internet |

### La trampa de `/auth/`

Es el error que más tiempo cuesta en esta sección, y es sutil. La tentación es declarar todo `/api/v1/auth/**` como público, porque el login y el registro lo son. Pero `GET /api/v1/auth/me` vive bajo el mismo prefijo y **exige token**. Si lo dejan público, cualquiera lo llama sin autenticar y el servicio tiene que responder 401 por su cuenta, lo que funciona pero desplaza la responsabilidad al lugar equivocado.

La lista blanca del filtro global es de **rutas exactas**, no de prefijos: `/api/v1/auth/registro` y `/api/v1/auth/login`, y nada más. Es la misma precisión que la guía maestra ya pedía para el interceptor de Retrofit en Android, aplicada del otro lado del cable.

### El filtro global de JWT

Un `GlobalFilter` en el gateway, que corre antes de cualquier enrutamiento:

1. Si la ruta está en la lista blanca de rutas públicas, deja pasar sin mirar nada.
2. Si no hay cabecera `Authorization`, o no empieza con ` Bearer  `, responde **401** con un cuerpo `ApiError` en JSON.
3. Valida firma y expiración. Si falla, responde **401** con el mismo formato.
4. Si el token es válido, deja pasar la petición hacia el servicio destino.

Tres precisiones sobre ese filtro:

- **El gateway responde 401, nunca 403.** La distinción que la guía maestra ya marcaba se vuelve geográfica: el **401 lo emite el gateway** (no hay token, o no sirve) y el **403 lo emite el servicio de destino** (el token sirve pero falta el rol). Si en una prueba les llega un 403 sin haber mandado token, el filtro del gateway está mal armado. Ahora es trivial de localizar.
- **El cuerpo del error sale del gateway en formato `ApiError`.** Es lo que permite que el interceptor de errores de Retrofit siga siendo uno solo. Sin esto, un 401 del gateway llega con la forma de error por defecto de Spring Cloud Gateway, que es distinta a la de los servicios, y la app tiene dos formatos de error que manejar.
- **El gateway es una aplicación reactiva.** Spring Cloud Gateway corre sobre WebFlux. Agregarle `spring-boot-starter-web` al `pom.xml` rompe el arranque o lo degrada de forma difícil de diagnosticar. Es la equivocación más común al crear este proyecto, y se evita generándolo desde el initializr seleccionando solo el gateway.

Una advertencia de versión que sí importa: **el nombre del artefacto de Spring Cloud Gateway y el prefijo de sus propiedades de configuración cambiaron en versiones recientes de Spring Cloud.** No puedo confirmarte cuál es la forma vigente hoy. Genera el proyecto desde el initializr y copia los nombres de propiedad desde la documentación de esa versión exacta, no de un tutorial. Un prefijo equivocado no da error: el gateway arranca sin rutas y todo responde 404.

### Descubrimiento: Eureka o enrutamiento estático

|  | Eureka (recomendado) | Enrutamiento estático |
| --- | --- | --- |
| Cómo funciona | Un quinto proceso en el puerto 8761. Cada servicio se registra al arrancar; el gateway resuelve `lb://catalog-service` contra el registro | Cada ruta del gateway apunta a `http://localhost:8082` y similares, leídos de `application.properties` |
| A favor | Es lo que un docente espera ver en una arquitectura Spring Cloud. Un servicio puede cambiar de puerto sin tocar el gateway. Da material real para el informe | Un proceso menos que levantar en cada sesión de trabajo y en la demo. Cero configuración nueva |
| En contra | Un proceso más, una dependencia más por servicio, y un modo de falla nuevo: si Eureka no está arriba, el gateway no resuelve nada | No demuestra descubrimiento de servicios, que suele ser parte de lo que se evalúa en una unidad de microservicios |
| Cuándo decidirlo | Sprint 1, no después |  |

Recomiendo Eureka **si el docente lo exige o si la rúbrica nombra descubrimiento de servicios**, y enrutamiento estático en cualquier otro caso. Es una de las tres preguntas marcadas **Confirmar**.

Si van por el estático y después les piden Eureka, el cambio es acotado: una dependencia de cliente por servicio, un proceso nuevo, y cambiar `http://localhost:8082` por `lb://catalog-service` en las rutas. No es un refactor, es una tarde. Diseñen las rutas con la URL en una propiedad externa desde el principio y ese cambio no toca código.

### Dos cosas que se mudan al gateway

- **CORS.** Deja de estar en cada servicio y vive solo en el gateway, porque es el único que recibe peticiones de navegadores. Si lo configuran en los dos lados, las cabeceras se duplican y el navegador rechaza la respuesta. Es un fallo que solo aparece desde Swagger UI, nunca desde Android.
- **La traducción de fallos de red.** Si `catalog-service` está caído, el gateway devuelve su propio error. Configúrenlo para que ese caso salga como **503** con un `ApiError`, no como el error por defecto, para que la app Android pueda mostrar "servicio no disponible" en vez de un mensaje genérico.

### Swagger, ahora repartido

Cada servicio expone su propio Swagger UI en su propio puerto: 8081, 8082 y 8083. El gateway **no agrega** las tres especificaciones en una sola por omisión.

Para el MVP, lo pragmático es documentar las tres direcciones en el `README.md` y mostrarlas así en la defensa, que además deja a la vista la descomposición. Existen formas de agregar varias especificaciones OpenAPI detrás de un gateway, pero no puedo confirmarte cómo se configuran en la versión que vayan a usar; si lo intentan, verifíquenlo en la documentación de springdoc y trátenlo como una mejora opcional del Sprint 4, nunca como un bloqueante.

## Estructura del repositorio y de cada servicio

Monorepo, un solo historial de Git, un `pom.xml` padre que fija las versiones para los cinco módulos de backend.

```
our-sour/
├── backend/
│   ├── pom.xml                  (padre: versiones de Spring Boot y del BOM de Spring Cloud)
│   ├── oursour-common/          (solo lo transversal: ver la regla de abajo)
│   ├── api-gateway/
│   ├── auth-service/
│   ├── catalog-service/
│   ├── order-service/
│   └── eureka-server/           (solo si confirman Eureka)
├── android/
├── docs/
│   ├── api-contract.md          (el contrato público, sin cambios)
│   └── internal-contract.md     (NUEVO: el endpoint Feign entre order y catalog)
├── docker-compose.yml           (opcional: MySQL con los tres esquemas)
└── README.md
```

### La regla del módulo compartido

`oursour-common` contiene **tres cosas y ninguna más**: la clase `ApiError`, las constantes de los nombres de cabecera, y el validador de JWT que `catalog-service` y `order-service` necesitan por igual.

Lo que **nunca** entra: entidades JPA, DTO de dominio, repositorios, servicios. Un módulo compartido que crece hacia el dominio reconstruye el monolito con pasos extra, y el síntoma es que cambiar un campo obliga a recompilar los tres servicios. Escriban esa regla en un comentario al inicio del `pom.xml` del módulo, porque la tentación aparece en el Sprint 3, bajo presión, y a esa altura el argumento ya se olvidó.

Si prefieren no tener módulo compartido, la alternativa es duplicar esas tres piezas en `catalog-service` y `order-service`. Son unas 150 líneas repetidas una vez. También es defendible, y es lo que haría si el tiempo del Sprint 1 aprieta: un módulo compartido mal usado hace más daño que código duplicado.

> **Decisión tomada:** se eligió duplicar. `ApiError`, el filtro y el validador de JWT viven en el paquete `error/` y `security/` de cada servicio, y la carpeta `oursour-common` se eliminó. Tampoco hay `pom.xml` padre: cada servicio fija las mismas versiones en su propio `pom.xml`.

### `auth-service` — el único que emite tokens

```
cl.oursour.auth
├── AuthServiceApplication
├── config          OpenApiConfig
├── security        SecurityConfig · JwtService · JwtAuthenticationFilter
│                   UsuarioDetailsServiceImpl · AuthEntryPointJwt
├── entity          Usuario · Rol
├── repository      UsuarioRepository · RolRepository
├── service         AuthService
├── controller      AuthController
├── dto             RegistroRequest · LoginRequest · AuthResponse · UsuarioResponse
├── mapper          UsuarioMapper
└── exception       GlobalExceptionHandler · EmailYaRegistradoException
```

Es el servicio más chico y el primero que tiene que funcionar, porque sin token no se prueba nada de los otros dos. `JwtService` —la clase que **firma**— existe solo aquí. Es la única que conoce la clave secreta para emitir.

### `catalog-service` — el más pesado

```
cl.oursour.catalog
├── CatalogServiceApplication
├── config          OpenApiConfig
├── security        SecurityConfig · JwtAuthenticationFilter (valida, no emite)
├── entity          Ingrediente · Receta · Producto · ConsultaIngrediente
│                   RecetaIngrediente + RecetaIngredienteId (@EmbeddedId)
│   └── enums       CategoriaIngrediente · UnidadMedida
├── repository      IngredienteRepository · RecetaRepository
│                   RecetaIngredienteRepository · ProductoRepository
│                   ConsultaIngredienteRepository
├── service         RecetaMatchService · RecetaService · IngredienteService
│                   ProductoService · MetricaService
├── controller      IngredienteController · RecetaController · ProductoController
│                   AdminMetricaController · InternalProductoController
├── dto             (request + response, incluidos MatchRequest y MatchResponse)
├── mapper
└── exception
```

Seis de las once clases de servicio del sistema viven aquí, y `RecetaMatchService` sigue siendo el corazón del MVP sin un solo cambio: todas las tablas que toca están en su propio esquema. `InternalProductoController` es la pieza nueva, y es la que sirve a Feign.

### `order-service` — el único con un cliente Feign

```
cl.oursour.order
├── OrderServiceApplication        (@EnableFeignClients)
├── config          OpenApiConfig · FeignConfig (RequestInterceptor + tiempos de espera)
├── security        SecurityConfig · JwtAuthenticationFilter (valida, no emite)
├── entity          Pedido · ItemPedido
│   └── enums       EstadoPedido (con el método de transiciones válidas)
├── repository      PedidoRepository · ItemPedidoRepository
├── client          CatalogClient (@FeignClient)
│                   ProductoSnapshotResponse (DTO propio, no compartido)
│                   CatalogErrorDecoder
├── service         PedidoService
├── controller      CarritoController · PedidoController · AdminPedidoController
├── dto
├── mapper
└── exception       CatalogNoDisponibleException · ReglaNegocioException
```

El paquete `client` es el único paquete nuevo de toda la arquitectura, y conviene que esté aislado así: toda la dependencia de `order-service` hacia el exterior cabe en tres clases, y eso es lo que lo hace fácil de doblar en las pruebas.

### `api-gateway` — sin base de datos ni JPA

```
cl.oursour.gateway
├── ApiGatewayApplication
├── config          CorsConfig · RouteConfig (si declaran rutas por código)
├── filter          JwtGlobalFilter (implements GlobalFilter)
├── security        JwtValidator (valida firma y expiración; no emite)
└── dto             ApiError
```

Sin `entity`, sin `repository`, sin JPA, sin `spring-boot-starter-web`. Si alguno de esos aparece en el `pom.xml` del gateway, algo se entendió al revés.

### La clave secreta del JWT, ahora en cuatro lugares

Los cuatro procesos necesitan la misma clave: `auth-service` para firmar, los otros tres para verificar. Eso multiplica por cuatro la superficie de RNF-06, el requisito que la guía maestra marcaba como el único que no se arregla después.

Una sola variable de entorno, leída por los cuatro `application.properties`, y los cuatro archivos con valores locales en `.gitignore` **desde el primer commit**. Una clave subida y luego borrada sigue en el historial de Git, y ahora puede estar en cuatro archivos distintos en cuatro commits distintos.

### La trampa de versiones que sí les va a pasar

Spring Cloud se versiona aparte de Spring Boot, y **cada versión de Spring Cloud es compatible solo con un rango de versiones de Spring Boot**. Un BOM de Spring Cloud desalineado con la versión de Spring Boot produce errores de arranque que no mencionan la causa real y que se buscan durante horas en el lugar equivocado.

No te doy números: mi información sobre versiones puede estar desactualizada y un valor equivocado en el `pom.xml` les cuesta una tarde. Generen los cinco proyectos desde el initializr de Spring **el mismo día**, seleccionando ahí las dependencias de Spring Cloud, y dejen que el initializr elija la combinación. Anoten las dos versiones en el `README.md` y no las toquen durante el semestre.

## Impacto en Android: casi ninguno, y eso es el punto

**La app sigue hablando con un solo host.** `BASE_URL` apunta al gateway —`http://10.0.2.2:8080/` desde el emulador— y las 29 rutas `/api/v1/...` responden exactamente igual que antes. Las seis interfaces Retrofit, el interceptor del token, los modelos de dominio, Room, los ViewModels y las ocho pantallas Compose no cambian.

Esa invariancia es el argumento más fuerte a favor del gateway, y conviene decirlo así en la defensa: **el cliente no sabe ni tiene por qué saber cuántos servicios hay detrás.** Si mañana `catalog-service` se parte en dos, la app no se entera.

| Pieza de la capa de red | Cambia | Por qué |
| --- | --- | --- |
| `BASE_URL` por tipo de compilación | No | Ya apuntaba a un host y un puerto; ahora ese puerto es el del gateway |
| `AuthApi`, `IngredienteApi`, `RecetaApi`, `ProductoApi`, `CarritoApi` | No | Mismas rutas, mismos cuerpos, mismos códigos |
| `AdminApi` | No | Sus métodos ahora llegan a **dos** servicios distintos, y la interfaz no lo refleja porque no lo necesita |
| `AuthInterceptor` | No | Mismas dos guardas: sin token no se agrega la cabecera, y `/api/v1/auth/` se salta |
| El interceptor que expulsa en 401 | No | El 401 ahora lo emite el gateway en vez del filtro del monolito. Para la app es el mismo código |
| `network_security_config.xml` | **Más simple** | Una sola dirección y un solo puerto que permitir, no cuatro |
| El mapeo de `ApiError` a mensajes | **Sí, aditivo** | Dos códigos internos nuevos |

### Los dos códigos nuevos que la app tiene que manejar

1. **`PRODUCTO_INACTIVO` dentro de un 409.** El 409 del carrito pasa de dos casos a tres: stock insuficiente, pedido ya solicitado, y producto dado de baja mientras estaba en el carrito. Son tres mensajes distintos en pantalla.
2. **`CATALOGO_NO_DISPONIBLE` dentro de un 503.** No existía en el monolito, porque si el backend estaba caído no respondía nada. Ahora el sistema puede estar **parcialmente** disponible.

### El modo de falla nuevo: disponibilidad parcial

Esto es lo único realmente nuevo para el frontend. En el monolito, el backend estaba arriba o abajo. Ahora `auth-service` puede estar arriba y `catalog-service` caído: el usuario inicia sesión sin problema y la pantalla de despensa falla.

La buena noticia es que **el modelo de cuatro estados de interfaz de la guía maestra ya lo resuelve**, sin cambios de diseño. Cada pantalla resuelve su propia llamada y entra en `Error` por su cuenta, con su propio botón de reintentar. Una pantalla caída no arrastra a las demás.

Lo único que agregaría: que el mensaje de `Error` distinga "no hay conexión" (fallo de red, el teléfono sin datos) de "servicio no disponible" (503 del gateway, el backend respondió pero el servicio de atrás no). Son dos acciones distintas para el usuario, y con microservicios la segunda deja de ser hipotética.

### Para los dos, el flujo de trabajo con dobles es idéntico

Los dobles con respuestas falsas en duro en `data/repository` siguen funcionando igual, porque siempre implementaron las interfaces de `domain` y nunca supieron qué había al otro lado. El punto de sincronización al cerrar cada sprint —cambiar el doble por el Retrofit real— es una línea en el módulo de inyección de dependencias, exactamente como estaba planificado.

La única diferencia práctica: ese día hay que tener **cuatro procesos arriba** en vez de uno. Es la razón por la que `docker-compose` aparece en la sección de despliegue como algo más que un lujo.

## Trazabilidad actualizada: caso de uso contra servicio

De los 19 casos de uso, **solo tres cruzan una frontera de servicio**: CU-09, CU-10 y CU-11, los que tocan el carrito. Los otros dieciséis se resuelven enteros dentro de un proceso. Esa concentración es la medida de que la descomposición está bien hecha, y es la tabla que conviene tener a mano cuando pregunten "¿dónde está implementado esto?".

| CU | Endpoint | Servicio | Pantalla | Esquema y tablas |
| --- | --- | --- | --- | --- |
| CU-01 Registrarse | `POST /auth/registro` | `auth-service` | Acceso | `oursour_auth`: `usuario`, `usuario_rol`, `rol` |
| CU-02 Iniciar sesión | `POST /auth/login` | `auth-service` | Acceso | `oursour_auth`: `usuario`, `usuario_rol` |
| CU-03 Cerrar sesión | Ninguno | **Ninguno** (solo cliente) | Acceso | Ninguna |
| CU-04 Declarar ingredientes | `GET /ingredientes` | `catalog-service` | Despensa | `oursour_catalog.ingrediente` + Room |
| CU-05 Gestionar frecuentes | Ninguno | **Ninguno** (solo cliente) | Despensa | Solo Room |
| CU-06 Obtener recetas | `POST /recetas/match` | `catalog-service` | Recetas encontradas | `oursour_catalog`: `receta`, `receta_ingrediente`, `ingrediente` |
| CU-07 Ver faltantes | `POST /recetas/match` y `GET /productos/por-ingrediente` | `catalog-service` | Recetas encontradas y Detalle | `oursour_catalog.producto.ingrediente_id` |
| CU-08 Detalle de receta | `GET /recetas/{id}` | `catalog-service` | Detalle de receta | `oursour_catalog`: `receta`, `receta_ingrediente`, `producto` |
| CU-09 Agregar al carro | `POST /carrito/items` | `order-service` **→ Feign →** `catalog-service` | Detalle y Carrito | `oursour_order`: `pedido`, `item_pedido` |
| CU-10 Gestionar carro | `PUT` y `DELETE /carrito/items/{id}` | `order-service` **→ Feign** solo en `PUT` | Carrito | `oursour_order`: `pedido`, `item_pedido` |
| CU-11 Confirmar pedido | `POST /carrito/confirmar` | `order-service` **→ Feign →** `catalog-service` | Confirmación | `oursour_order.pedido` |
| CU-12 Consultar pedidos | `GET /pedidos` y `GET /pedidos/{id}` | `order-service` | Mis pedidos | `oursour_order`: `pedido`, `item_pedido` |
| CU-13 Cancelar pedido | `POST /pedidos/{id}/cancelar` | `order-service` | Mis pedidos | `oursour_order.pedido` |
| CU-14 Catálogo y stock | `POST`, `PUT`, `DELETE /productos` | `catalog-service` | Panel admin | `oursour_catalog.producto` |
| CU-15 Gestionar recetas | `POST`, `PUT`, `DELETE /recetas` | `catalog-service` | Panel admin | `oursour_catalog`: `receta`, `receta_ingrediente` |
| CU-16 Actualizar estado | `PATCH /admin/pedidos/{id}/estado` | `order-service` | Panel admin | `oursour_order.pedido` |
| CU-17 Métricas | `GET /admin/metricas/...` | `catalog-service` | Panel admin | `oursour_catalog`: `consulta_ingrediente`, `ingrediente`, `receta` |
| CU-18 Validar consistencia | Incluido en `/recetas/match` | `catalog-service` | Ninguna | `oursour_catalog.ingrediente` |
| CU-19 Registrar búsqueda | Incluido en `/recetas/match` | `catalog-service` | Ninguna | `oursour_catalog.consulta_ingrediente` |

El reparto final: `catalog-service` implementa nueve casos de uso, `order-service` seis, `auth-service` tres, y uno vive solo en el dispositivo. Es la confirmación numérica de que `catalog-service` es el servicio pesado, y de ahí sale la división del trabajo de más adelante.

### Tres cosas que la matriz deja a la vista

- **El panel del administrador es la única pantalla que habla con dos servicios.** Sus pestañas de mantenedor y métricas llegan a `catalog-service`, y su gestión de pedidos a `order-service`. La app no lo nota porque el gateway lo oculta, pero conviene saberlo al depurar: si la pestaña de pedidos falla y la de recetas funciona, el problema está en un servicio, no en la pantalla.
- **CU-03 sigue sin endpoint, y ahora su justificación es más fuerte.** Revocar un JWT en un sistema de cuatro procesos exigiría una lista negra compartida entre los tres servicios que validan, o un almacén común consultado en cada petición. Es exactamente el tipo de estado compartido que la arquitectura existe para evitar. Cerrar sesión borrando el token del dispositivo pasa de ser una simplificación a ser una decisión arquitectónica coherente.
- **CU-18 y CU-19 siguen sin pantalla y sin cruzar fronteras.** Ambos viven dentro de `RecetaMatchService`, en el mismo proceso y la misma transacción. El refactor no los tocó.

## Secuencia de construcción por sprint

Cada sprint queda con la misma carga para los dos: **13, 14, 15 y 10 puntos por persona**, 52 en total cada uno. La regla que atraviesa los cuatro sprints sigue siendo la misma —nadie espera a nadie— y la sostienen dos contratos: el público, entre backend y Android, y el interno, entre `order-service` y `catalog-service`.

**Cómo leer los puntos.** Cada tarjeta lleva una talla: S = 1, M = 2, L = 3. Son estimaciones mías de esfuerzo relativo, no horas medidas; sirven para comparar las dos columnas, no para predecir fechas. Recalibren después del Sprint 1 con lo que de verdad les tomó.

| Sprint | Dev A · identidad y pedidos | Dev B · catálogo y recomendación |
| --- | --- | --- |
| 1 · Cimientos | 13 | 13 (+1 si confirman Eureka) |
| 2 · Catálogo y carrito vacío | 14 | 14 |
| 3 · Match, Feign y compra | 15 | 15 |
| 4 · Administración y cierre | 10 | 10 |
| **Total** | **52** | **52** |

### Fase 0 · Días 1 y 2, en pareja

1. **Los cinco proyectos generados desde el initializr el mismo día**, con la misma versión de Spring Boot y el mismo BOM de Spring Cloud.
2. **`docs/api-contract.md`** actualizado: el claim `uid` del JWT y los códigos `PRODUCTO_INACTIVO`, `NO_ENCONTRADO` y `CATALOGO_NO_DISPONIBLE`.
3. **`docs/internal-contract.md`**: la ruta `GET /api/v1/internal/productos?ids=` y la forma exacta de `ProductoSnapshot`.
4. **Los tres esquemas MySQL**, con un usuario por esquema sin permisos cruzados.
5. **El secreto JWT como variable de entorno**, fuera de Git desde el primer commit.

### Sprint 1 · Cimientos (13 / 13)

**Dev A**

- [x] `auth-service`: esquema `oursour_auth` y seed con IDs fijos (S)
- [x] `auth-service`: entidades, repositorios y DTO de autenticación (M)
- [x] `auth-service`: seguridad JWT, con los claims `uid`, `email` y `roles` (L)
- [x] `auth-service`: `AuthService`, `AuthController` y `GlobalExceptionHandler` (M)
- [x] `api-gateway`: rutas de `/auth/**`, `JwtGlobalFilter` y 401 con `ApiError` (L)
- [ ] Android: `RetrofitClient` y `AuthInterceptor` con sus dos guardas (M)

**Dev B**

- [x] `catalog-service`: esquema `oursour_catalog` y seed base (M)
- [x] `catalog-service`: enums, entidades con `@EmbeddedId` y repositorios, arrancando con `ddl-auto` en `validate` (M)
- [ ] Android: proyecto Compose, tema Material 3 y `BASE_URL` apuntando al gateway (M)
- [ ] Android: `SessionDataStore` (S)
- [ ] Android: Room con `IngredienteCacheEntity` y `DespensaEntity` (M)
- [ ] Android: dominio, `AuthRepositoryImpl` con dobles, pantallas de Login y Registro (M)
- [ ] Android: grafos de navegación `auth` y `main` (M)
- [ ] `eureka-server`, solo si se confirma (S)

El Sprint 1 es el único donde las rebanadas se cruzan: B construye las pantallas de acceso mientras A construye el backend que las respalda. Es deliberado, porque A carga el gateway y la seguridad, que no se pueden partir. `AuthInterceptor` (A) lee el token de `SessionDataStore` (B): acuerden la interfaz el primer día y cada uno dobla la parte del otro.

**Cierra cuando** el login funciona desde la app a través del puerto 8080 y `catalog-service` arranca validando su esquema.

### Sprint 2 · Catálogo y carrito vacío (14 / 14)

**Dev A**

- [x] `order-service`: esquema `oursour_order` con `nombre_producto`, `sku` y `usuario_email` desde el inicio (M)
- [x] `order-service`: entidades y `EstadoPedido` con su método de transiciones (M)
- [x] `order-service`: `SecurityConfig` y extracción de `oursour-common` (M) — se optó por duplicar las piezas en cada servicio, sin módulo común
- [x] `order-service`: `GET /carrito` que crea el carrito `ABIERTO` (S)
- [x] `api-gateway`: rutas de `/carrito/**` y `/pedidos/**` (S)
- [x] `docker-compose` con MySQL y los tres esquemas, más el script de arranque (M)
- [ ] Android: componentes chip, buscador y pestañas de categoría (M)
- [ ] Android: primer APK release firmado, aunque la app esté a medias (M)

**Dev B**

- [x] `catalog-service`: DTO y mappers de ingrediente y producto (M)
- [x] `catalog-service`: `IngredienteService` y `ProductoService` con baja lógica (M)
- [x] `catalog-service`: controladores, reglas por rol y rutas en el gateway (M)
- [x] `catalog-service`: **endpoint interno** `GET /api/v1/internal/productos` (S)
- [x] `catalog-service`: seed ampliado a 25-30 ingredientes y 10-12 productos (M)
- [ ] Android: `IngredienteApi` y repositorio red → Room → `Flow` (L)
- [ ] Android: `DespensaViewModel` y `DespensaScreen`, probada en modo avión (M)

Los componentes de la despensa los construye A para que B no cargue la pantalla y sus piezas en el mismo sprint. B los consume en `DespensaScreen`. El endpoint interno va aquí aunque nadie lo use todavía: desbloquea el Sprint 3 de A.

**Cierra cuando** la despensa funciona contra el backend real por el gateway, el endpoint interno responde desde Swagger en el 8082, y los wireframes están revisados por el socio formador.

### Sprint 3 · Match, Feign y compra (15 / 15)

El sprint de riesgo, ahora repartido por igual. Cada uno empieza por lo difícil de su lado.

**Dev A**

- [x] `order-service`: `CatalogClient`, `FeignConfig`, `CatalogErrorDecoder` y **prueba de humo** de propagación del token (M)
- [x] `order-service`: `PedidoService` completo y sus controladores (L)
- [x] `order-service`: pruebas de `PedidoService` y los seis casos de frontera (M)
- [ ] Android: `CarritoApi` (S)
- [ ] Android: `CarritoRepository` singleton con `StateFlow`, **antes que las pantallas** (M)
- [ ] Android: fila de producto con precio y botón de agregar al carro (S)
- [ ] Android: `CarritoScreen` con la confirmación como estado (M)
- [ ] Android: `RecetaDetalleScreen`, con los faltantes y el botón de agregar (M)

**Dev B**

- [x] `catalog-service`: DTO del match, revisados en pareja (M)
- [x] `catalog-service`: consulta SQL y `RecetaMatchService` (L)
- [x] `catalog-service`: pruebas unitarias del match, **en el mismo Pull Request** (M)
- [x] `catalog-service`: entidad `ConsultaIngrediente` y registro de cada búsqueda (RF-19) (M)
- [x] `catalog-service`: lectura de detalle de receta, controlador y ruta (S)
- [ ] Android: `RecetaApi` (S)
- [ ] Android: tarjeta de receta (S)
- [ ] Android: `ResultadosScreen` con los cuatro estados de interfaz (L)

El detalle de receta lo construye A porque es la pantalla donde la receta se convierte en compra: su lógica nueva es el botón de agregar, que pertenece al carrito. Consume `RecetaApi`, que es de B, a través del contrato.

**Cierra cuando** el recorrido despensa → resultados → detalle → carrito → confirmar funciona con los cuatro procesos arriba.

### Sprint 4 · Administración y cierre (10 / 10)

**Dev A**

- [x] `order-service`: cambio de estado de pedido por el administrador (S)
- [x] `api-gateway`: rutas `/admin/metricas/**` y `/admin/pedidos/**`, en ese orden (S)
- [ ] Pruebas de integración de `order-service` y el script de humo por el gateway (M) — el script de humo está listo (`backend/scripts/smoke-test.sh`); faltan las pruebas de integración de order
- [x] `OpenApiConfig` en `auth-service` y `order-service` (S)
- [ ] Android: `PedidosScreen` con historial y cancelación (M)
- [ ] Android: pestaña de pedidos del panel de administrador (M)
- [ ] Android: `network_security_config.xml` con las direcciones de demo (S)

**Dev B**

- [x] `catalog-service`: `MetricaService` y endpoints de métricas (M)
- [x] `catalog-service`: mantenedor de recetas con sus ingredientes (CU-15) (M)
- [x] Pruebas de integración de `catalog-service` (M)
- [ ] Android: `AdminApi` y el contenedor de pestañas de `AdminScreen` (S)
- [ ] Android: pestañas de mantenedor de catálogo y de métricas (M)
- [ ] Android: APK release final instalado en un teléfono limpio (S)

Los 10 puntos del Sprint 4 dejan margen a propósito: es el sprint del informe, del video y de los ensayos de la demo, que no tienen talla pero sí consumen la quincena.

### Las siete precedencias que no conviene reordenar

1. Los **dos contratos**, antes que cualquier código.
2. Los **cinco proyectos generados el mismo día**, con las mismas versiones.
3. El **endpoint interno** (B, Sprint 2), antes del cliente Feign (A, Sprint 3).
4. La **prueba de humo de Feign**, antes de la lógica del carrito.
5. Los **dobles** de cada uno, antes de que exista la pieza real del otro.
6. El **singleton del carrito**, antes de las pantallas que lo observan.
7. El **registro de búsquedas** (Sprint 3), antes del panel que las muestra (Sprint 4).

### Los dos archivos que los dos tocan

Las rutas del gateway, que son de A pero reciben rutas de B en los sprints 2 y 3, y `oursour-common`. Toda tarjeta que toque cualquiera de los dos lleva la etiqueta `contrato-api` y se avisa antes de mezclar.

## División del trabajo entre Dev A y Dev B

El reparto es por **rebanada vertical**: cada dev es dueño de un dominio completo, desde su base de datos hasta sus pantallas. Dev A toma identidad y pedidos; Dev B toma catálogo y recomendación. Los dos quedan con 52 puntos y los dos programan Spring Boot y Kotlin todo el semestre.

### Por qué cambió respecto de la versión anterior

La versión anterior partía por capa técnica: A con la infraestructura y B con `catalog-service` más casi todo Android. Medida en puntos, esa partición daba aproximadamente 38 para A y 66 para B, con el Sprint 3 de B como la quincena más pesada del proyecto. Las dos descargas que yo había puesto lo aliviaban, pero no lo corregían.

La rebanada vertical corrige tres cosas a la vez:

1. **La carga.** 52 y 52, y ningún sprint difiere en más de un punto entre los dos.
2. **La defensa oral.** Cada uno puede explicar un flujo completo de punta a punta: A, del login al pedido confirmado; B, de la despensa a la receta recomendada. Con la partición por capa, ninguno de los dos había construido un recorrido entero.
3. **La nota individual.** Si la rúbrica evalúa a cada integrante, los dos muestran backend, Android, pruebas y una pieza de infraestructura.

### Matriz de responsabilidades

| Área | Dev A · identidad y pedidos | Dev B · catálogo y recomendación |
| --- | --- | --- |
| Servicios propios | `api-gateway`, `auth-service`, `order-service` | `catalog-service`, `eureka-server` si se confirma |
| Esquemas | `oursour_auth`, `oursour_order` | `oursour_catalog` |
| Pieza de mayor riesgo | Cliente Feign y propagación del token | Algoritmo de match y sus pruebas |
| Contrato interno | Lo consume (`CatalogClient`) | Lo implementa (endpoint interno) |
| Android: red | `RetrofitClient`, `AuthInterceptor`, `CarritoApi` | `IngredienteApi`, `RecetaApi`, `AdminApi` |
| Android: datos locales | `CarritoRepository` singleton | `SessionDataStore`, Room y despensa |
| Android: pantallas | Carrito, Detalle de receta, Mis pedidos, pestaña de pedidos del admin | Login, Registro, navegación, Despensa, Resultados, contenedor del admin con pestañas de catálogo y métricas |
| Android: componentes | Chip, buscador, pestañas de categoría, fila de producto con botón de agregar | Tarjeta de receta |
| Infraestructura | `docker-compose`, script de arranque, primer APK firmado, `network_security_config` | Proyecto Android base y tema, APK release final |
| Pruebas | `PedidoService`, `ErrorDecoder`, seis casos de frontera, script de humo por el gateway | `RecetaMatchService`, integración de `catalog-service` |
| Informe | Arquitectura de microservicios, gateway, identidad y Feign, flujo de compra | Modelo de catálogo, algoritmo de match, Room y despensa, métricas |
| En pareja | Los dos contratos, `oursour-common`, el guion y el video de la demo |  |

### Los cruces deliberados

Una rebanada pura no cuadra en todos los sprints, así que cuatro piezas están del lado "equivocado" a propósito. Conviene saber por qué, para no deshacerlas por intuición:

- **Login, Registro y navegación son de B** (Sprint 1). A carga ese sprint con el gateway y la seguridad, que no se pueden partir.
- **Los componentes de la despensa son de A** (Sprint 2). Así B no carga la pantalla y todas sus piezas en la misma quincena.
- **El detalle de receta es de A** (Sprint 3). Su lógica nueva es agregar al carro, que es del dominio de A.
- **Las pruebas de integración se parten por servicio** (Sprint 4), en vez de dejarlas todas a quien tomó el gateway.

Cada cruce obliga a consumir algo del otro a través de un contrato, que es justamente lo que la arquitectura quiere demostrar.

### Cómo se mantiene el equilibrio durante el semestre

1. **Nadie espera a nadie.** B dobla `CarritoRepository` si lo necesita antes; A dobla `CatalogClient` con una implementación local de la interfaz si el endpoint interno se atrasa. Quince líneas cada doble.
2. **Revisión cruzada obligatoria.** Cada Pull Request lo revisa el otro. Con rebanadas verticales, revisar es la única forma de conocer el dominio ajeno antes de la defensa.
3. **Recalibrar al cierre de cada sprint.** Si un lado terminó con dos o más puntos de diferencia, la próxima tarjeta pequeña del lado cargado pasa al otro. Las candidatas naturales a moverse, por estar detrás de un contrato: `OpenApiConfig`, `network_security_config`, la tarjeta de receta, y el contenedor de `AdminScreen`.
4. **Lo que nunca se mueve:** `RecetaMatchService` con sus pruebas, y el cliente Feign con su prueba de humo. Son las dos piezas de más riesgo y cada una necesita un dueño único que la entienda entera.

### Etiquetas del tablero

A las de la guía maestra se agregan dos familias:

- **Por servicio**: `gateway`, `auth`, `catalog`, `order`. La etiqueta `backend` sola deja de ser informativa con cuatro procesos.
- **Por dueño**: `dev-a`, `dev-b`. Se asigna la persona real cuando decidan quién es quién; la etiqueta deja el reparto visible desde ya y permite mostrar el equilibrio con un filtro.

## Pruebas y despliegue de un sistema distribuido

El anexo pide pruebas unitarias y nada más. El refactor agrega un nivel que no existía —la frontera entre servicios— y no conviene ignorarlo, porque es exactamente donde van a fallar.

| Nivel | Herramienta | Qué cubre | Cuántas | Quién |
| --- | --- | --- | --- | --- |
| Unitarias de `catalog-service` | JUnit con Mockito | `RecetaMatchService`: match, cobertura, clasificación, casos borde | 15 a 20 | Dev B |
| Unitarias de `order-service` | JUnit con Mockito, **con `CatalogClient` doblado** | `PedidoService`: transiciones de estado, recálculo del total, qué hace ante cada respuesta del catálogo | 12 a 18 | Dev A |
| **Unitarias del `ErrorDecoder`** *(nuevo)* | JUnit, sin Spring | Que un 404 del catálogo se convierta en `NO_ENCONTRADO` y un fallo de red en `CATALOGO_NO_DISPONIBLE` | 4 a 6 | Dev A |
| Integración por servicio | `@SpringBootTest` con MockMvc | Que cada servicio responda sus propios códigos, llamado en **su puerto directo** | 8 a 12 | Cada uno el suyo |
| **Humo a través del gateway** *(nuevo)* | Script con `curl`, o una colección de Postman | 401 sin token, 403 por rol, el recorrido de compra completo | 10 a 12 pasos | En pareja |
| Unitarias de ViewModel | JUnit con corrutinas de prueba | Loading, Success, Empty y Error | 8 a 12 | Dev B |
| Instrumentadas de UI | Compose UI Test | Solo el recorrido de la demo | 1 o 2 | Dev B |
| Aceptación | Manual, con guión | Los 19 RF | 19 | En pareja |

### Dos decisiones de prueba que ahorran herramientas

1. **`CatalogClient` es una interfaz**, así que Mockito lo dobla sin ningún servidor HTTP de por medio. Todas las pruebas de `PedidoService` corren en milisegundos y no necesitan que `catalog-service` esté arriba. No monten WireMock ni un servidor de pruebas para esto.
2. **El `ErrorDecoder` se prueba solo**, como una clase cualquiera: recibe una respuesta y devuelve una excepción. No necesita Spring ni red. Es la prueba más barata de todo el proyecto y cubre el caso que más confunde en la demo.

Lo que **no** vale la pena en este MVP: pruebas de contrato automatizadas entre servicios, y pruebas de extremo a extremo que levanten los cinco procesos. El script de humo manual cumple la misma función a una fracción del costo, y es lo que van a correr antes de cada entrega de todos modos.

### Los seis casos de frontera que no pueden fallar

A los ocho de la guía maestra, agreguen estos seis. Todos nacen del refactor:

- [x] **La cabecera se propaga.** Agregar al carrito con un token válido funciona. Si el `RequestInterceptor` falla, `catalog-service` responde 401 y la app recibe un 500 inexplicable
- [x] **`catalog-service` apagado.** Agregar al carrito devuelve 503 con `CATALOGO_NO_DISPONIBLE` en menos de unos segundos, no un 500 ni una petición colgada
- [x] **Producto dado de baja con el carrito abierto.** Confirmar devuelve 409 con `PRODUCTO_INACTIVO`, y el pedido no cambia de estado
- [x] **Renombrar un producto en el catálogo.** Un pedido ya confirmado sigue mostrando el nombre y el precio que tenía al comprar
- [x] **Llamada directa al puerto 8082 sin token: 401.** Es la prueba de que el servicio no confía ciegamente en el gateway. Si responde 200, la validación doble no está puesta
- [x] **`GET /api/v1/internal/productos` a través del gateway: 404.** El endpoint de Feign no está expuesto hacia afuera

El quinto y el sexto son los que un docente con criterio va a probar en la defensa, y son triviales de verificar con dos comandos `curl`. Déjenlos en el script de humo.

### Levantar el sistema: de un proceso a cinco

| Paso | Qué se levanta | Cómo saber que está listo |
| --- | --- | --- |
| 1 | MySQL con los tres esquemas | Las tres bases responden y Flyway corrió en cada una |
| 2 | `eureka-server` (8761) | Su panel abre en el navegador, vacío |
| 3 | `auth-service` (8081), `catalog-service` (8082), `order-service` (8083), en cualquier orden | Los tres aparecen registrados en el panel de Eureka |
| 4 | `api-gateway` (8080) | `POST /api/v1/auth/login` responde a través del 8080 |

Sin Eureka son cuatro pasos y el orden importa menos todavía: el gateway no necesita que los servicios estén arriba para arrancar, solo responde 503 mientras no lo estén.

**Monten `docker-compose` al menos para MySQL, y escriban un script de arranque para el resto.** En el monolito, levantar el backend era un comando; ahora son cuatro ventanas de terminal y un orden que recordar. Si eso no está automatizado, cada sesión de trabajo empieza con cinco minutos de ceremonia y la demo empieza con nervios.

Una advertencia práctica que conviene medir antes de la demo: **cuatro o cinco JVM de Spring Boot corriendo a la vez consumen varios cientos de megabytes cada una.** No puedo darte una cifra confiable porque depende de la versión, de la JVM y de la configuración; lo que sí vale es probarlo en el notebook que van a usar en la presentación, con el emulador de Android abierto al mismo tiempo, antes del Sprint 4. Si el equipo no da, Eureka es lo primero que se saca.

### La demostración

Lo bueno del gateway: **desde el teléfono sigue habiendo un solo puerto que alcanzar**, el 8080. El cortafuegos del notebook necesita una sola excepción, y la configuración de seguridad de red de Android una sola dirección. En eso el refactor simplifica.

Lo malo: hay cuatro procesos más que pueden no haber arrancado, y el síntoma de un servicio caído —un 503— se parece lo suficiente a un problema de red como para confundir bajo presión.

Tres respaldos, en orden de fiabilidad:

1. **Todo en el mismo equipo, con el emulador apuntando a `10.0.2.2:8080`.** Es el respaldo que nunca falla y el que recomiendo para la demo principal con esta arquitectura. No demuestra la app en un teléfono real, y a cambio elimina la red entera como fuente de fallo.
2. **Hotspot desde el teléfono hacia el notebook**, con el APK compilado después de levantar el hotspot o con la dirección configurable en la app.
3. **Video corto de la demo**, grabado con el seed recién recreado. Con cinco procesos, la probabilidad de que algo no arranque el día de la presentación sube lo suficiente como para que el video deje de ser opcional.

Antes de la presentación, verifiquen la cadena completa con el APK real: `curl` al 8080, los tres servicios registrados, el recorrido de compra entero, y el panel de métricas mostrando las búsquedas recién hechas.

### Qué se agrega al repositorio al entregar

A la lista de la guía maestra:

- [x] `docker-compose.yml` que levante MySQL con los tres esquemas desde cero
- [x] Script de arranque de los cinco procesos, con el orden documentado
- [x] `docs/internal-contract.md`, el contrato de Feign
- [x] Las tres direcciones de Swagger en el `README.md`, no solo una
- [x] El script de humo con `curl`, que es además la evidencia más rápida de que el sistema funciona sin abrir la app
- [ ] Sin la clave JWT en el historial de Git, revisada en **los cuatro** `application.properties`

## Riesgos, verificaciones pendientes y preguntas abiertas

### Los ocho riesgos que el refactor introduce

| Riesgo | Cuándo aparece | Señal temprana | Mitigación |
| --- | --- | --- | --- |
| Versiones desalineadas entre Spring Boot y el BOM de Spring Cloud | Sprint 1 | Un error de arranque que no menciona la causa real | Generar los cinco proyectos desde el initializr **el mismo día** |
| Prefijo de propiedades del gateway equivocado | Sprint 1 | El gateway arranca sin error y **todo** responde 404 | Copiar los nombres de la documentación de esa versión exacta, nunca de un tutorial |
| La cabecera `Authorization` no se propaga en Feign | Sprint 3 | Un 500 al agregar al carrito, con un 401 en el log de `catalog-service` | La prueba de humo de Feign, antes de la lógica del carrito |
| El endpoint interno de `catalog-service` llega tarde | Sprint 3 | Dev A sin poder avanzar | Entregarlo en el **Sprint 2**, y doblar `CatalogClient` si aun así se atrasa |
| El Sprint 3 se atrasa para uno de los dos (es el de 15 puntos) | Sprint 3 | Tarjetas acumuladas en Review al cierre de la primera semana | Mover una tarjeta S detrás de contrato al otro lado; nunca el match ni el cliente Feign |
| Alguien resuelve un apuro con un `JOIN` entre esquemas | Sprint 3, bajo presión | Una consulta que nombra dos esquemas | Un usuario MySQL por servicio, sin permisos cruzados. Es la única mitigación que funciona sola |
| `oursour-common` crece hacia el dominio | Sprint 3 | Un DTO de catálogo dentro del módulo común | La regla escrita en el `pom.xml` del módulo, no en la memoria de nadie |
| El equipo no da para cinco JVM más el emulador | Sprint 4 o la demo | El notebook pelea con la memoria al levantar todo | Medirlo en el Sprint 3, no el día anterior. Eureka es lo primero que se saca |

### Tres RNF nuevos para la guía maestra

| ID | Requisito | Cómo se verifica |
| --- | --- | --- |
| RNF-14 | Cada servicio arranca y responde de forma independiente de los otros | Apagar dos servicios: el tercero sigue respondiendo sus propias rutas por su puerto |
| RNF-15 | Ningún servicio accede al esquema de otro | Inspección de los permisos del usuario MySQL de cada servicio |
| RNF-16 | La caída de un servicio de dominio no produce un 500 en el gateway | Apagar `catalog-service` y agregar al carrito: 503 con `ApiError`, en segundos, no colgado |

### Lo que hay que verificar contra documentación vigente

No te di ningún número de versión ni ninguna propiedad de configuración a propósito. Mi información sobre Spring Cloud, OpenFeign, Spring Security y Flyway puede estar desactualizada, y un nombre equivocado les cuesta una tarde. Verifiquen estos nueve puntos en el Sprint 1 y anoten lo que encuentren en el `README.md`:

- [x] El nombre del artefacto de Spring Cloud Gateway y **el prefijo de sus propiedades de rutas**, que cambió en versiones recientes
- [x] La combinación compatible entre la versión de Spring Boot y la del BOM de Spring Cloud
- [x] Los nombres exactos de las propiedades de tiempo de espera de conexión y de lectura de OpenFeign
- [x] La firma vigente de `RequestInterceptor` y de `ErrorDecoder` en la versión de Feign que fijen
- [ ] Si la anotación de cliente de Eureka sigue siendo necesaria o el registro es automático con la dependencia
- [ ] Cómo se configura el esquema destino de Flyway, para que cada servicio migre solo el suyo
- [x] La forma vigente de declarar el `SecurityFilterChain` (ya estaba en la guía maestra; ahora hay que hacerlo tres veces)
- [ ] La sintaxis de columnas generadas en su versión de MySQL, si usan el índice único parcial del carrito
- [ ] Si springdoc puede agregar las tres especificaciones OpenAPI detrás del gateway, y cómo

### Seis limitaciones nuevas para declarar en el informe

La guía maestra ya pedía declarar las limitaciones antes de que las encuentre el profesor. El refactor agrega seis:

1. **No hay transacción distribuida.** Entre validar el stock y confirmar el pedido existe una ventana de carrera, aceptada porque el stock no se descuenta.
2. **Los datos replicados son fotografías.** Un cambio en el catálogo no se propaga a los pedidos ya creados, que es lo correcto para un pedido y sería incorrecto para casi cualquier otra cosa.
3. **Sin tolerancia a fallos.** No hay circuit breaker, reintentos ni degradación elegante: si `catalog-service` cae, el carrito deja de funcionar y lo dice con un 503.
4. **Sin trazabilidad distribuida.** Depurar un error que cruza servicios significa leer dos logs y correlacionarlos a mano.
5. **Sin configuración centralizada.** Cambiar la clave JWT obliga a tocar cuatro archivos.
6. **Una sola instancia MySQL con tres esquemas**, no tres instancias. El aislamiento es lógico, no físico, y se sostiene con permisos.

Las seis son decisiones conscientes de alcance, no olvidos, y conviene que el informe las presente así: cada una con el patrón que la resolvería y la razón por la que no cabía en un MVP de un semestre con dos personas. Una limitación nombrada con su solución conocida demuestra más criterio que la misma limitación implementada a medias.

### Las preguntas abiertas, ahora siete

Las tres de la guía maestra que siguen vigentes, más cuatro nuevas. Las cuatro primeras conviene hacerlas **esta semana**, porque de sus respuestas depende el Sprint 1:

- [ ] ¿El anexo o la rúbrica exigen **un número específico** de microservicios? Tres de dominio es mi supuesto
- [ ] ¿Se evalúa **descubrimiento de servicios**? De eso depende si montan Eureka o enrutan estático
- [ ] ¿Se evalúan **patrones de resiliencia**? De eso depende si entra un circuit breaker
- [ ] ¿Se exige **contenerización** del backend, o basta con que corra local? De eso depende cuánto `docker-compose` hace falta
- [ ] ¿Se exige **descuento real de stock**? Sigue siendo la pregunta más cara: convierte el carrito en un flujo con reserva y compensación
- [ ] ¿Se evalúa manejo de sesión con **refresh token**? Sin cambios respecto a la guía maestra, salvo que ahora el endpoint vive en `auth-service`
- [ ] ¿Acepta **GitHub Projects** como equivalente a Trello? Sin cambios

Y lo que queda por decidir entre ustedes dos: quién es Dev A y quién es Dev B, las fechas reales de los tres hitos con Our Sour, y si el documento de casos de uso se actualiza con el estado `ABIERTO` —que sigue pendiente de la guía maestra y que el refactor no modifica, porque el ciclo de vida del pedido vive entero dentro de `order-service`.
