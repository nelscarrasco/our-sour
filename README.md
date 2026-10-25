# Our Sour — MVP (DSY1105)

App Android (Kotlin + Jetpack Compose) y backend de microservicios (Spring Boot + Spring Cloud + MySQL)
que recomienda recetas según los ingredientes que el usuario declara y le ofrece los productos Our Sour
que le faltan.

## Arquitectura

```mermaid
flowchart TB
    app["App Android"] --> gw["api-gateway :8080"]
    gw --> auth["auth-service :8081"]
    gw --> cat["catalog-service :8082"]
    gw --> ord["order-service :8083"]
    ord -- Feign --> cat
    auth --- dba[("oursour_auth")]
    cat --- dbc[("oursour_catalog")]
    ord --- dbo[("oursour_order")]
```

La app habla con **un solo host**, el gateway. Cada servicio tiene su propio esquema MySQL y no lee los
de los demás. Detalle completo en [`docs/arquitectura-microservicios.md`](docs/arquitectura-microservicios.md).

## Base de datos por microservicio

El esquema monolítico original se dividió en **tres esquemas MySQL aislados**, uno por servicio. Cada servicio
tiene su `schema.sql` y `data.sql` en `src/main/resources/`, y un usuario MySQL propio sin permisos sobre los
otros esquemas (RNF-15). **No hay FK entre servicios**: las claves foráneas que cruzaban dominios se eliminaron
y se reemplazaron por identificadores opacos; la integridad la dan el JWT validado y la validación por Feign,
no la base.

### `auth-service` → esquema `oursour_auth`

| | |
| --- | --- |
| Tablas | `rol`, `usuario`, `usuario_rol` |
| Responsabilidad | Registro, login, emisión y firma del JWT. Único servicio que firma tokens |
| Características | Contraseñas con BCrypt (`password_hash`, nunca en DTO de salida). `email` único. N:M usuario↔rol vía `@ManyToMany`. Las cuentas admin solo se crean por seed; el registro siempre asigna `ROLE_USER` |
| FK internas (se mantienen) | `usuario_rol → usuario`, `usuario_rol → rol` |

### `catalog-service` → esquema `oursour_catalog`

| | |
| --- | --- |
| Tablas | `ingrediente`, `producto`, `receta`, `receta_ingrediente`, `consulta`, `consulta_ingrediente`, `visita_receta` |
| Responsabilidad | Catálogo (ingredientes, productos, recetas), algoritmo de **match**, métricas y el endpoint interno. No llama a ningún otro servicio |
| Características | Baja lógica en todo (`activo`, nunca `DELETE`). `producto.ingrediente_id` = puente comercial (CU-07, qué insumo cubre un producto). `receta.producto_id` = producto protagonista. `receta_ingrediente` es entidad con `@EmbeddedId` y la columna `opcional` que decide el match. Índice en `receta_ingrediente.ingrediente_id` para acelerar el match. Precios en `DECIMAL`, enums como texto (`EnumType.STRING`) |
| Métricas | `consulta` (una fila por búsqueda), `consulta_ingrediente` (sus ingredientes) y `visita_receta` alimentan CU-17/CU-19. `usuario_id` es opaco y **anulable** a propósito (anonimizar sin perder la métrica agregada, Ley 21.719) |
| FK internas (se mantienen) | `producto → ingrediente`, `receta → producto`, `receta_ingrediente → receta/ingrediente`, `consulta_ingrediente → consulta/ingrediente`, `visita_receta → receta` |

### `order-service` → esquema `oursour_order`

| | |
| --- | --- |
| Tablas | `pedido`, `item_pedido` |
| Responsabilidad | Carrito (`pedido` en estado `ABIERTO`), pedidos, transiciones de estado y el cliente Feign hacia catalog |
| Características | Un carrito `ABIERTO` por usuario (lo valida `PedidoService` en una transacción). `total` derivado, lo recalcula el servicio. Transiciones de estado controladas por el enum `EstadoPedido`. Agregar dos veces el mismo producto suma cantidad (`UNIQUE (pedido_id, producto_id)`) |
| FK que murieron | `pedido.usuario_id → usuario` y `item_pedido.producto_id → producto`: ahora son identificadores **opacos sin FK** (viven en otros servicios) |
| Datos replicados | `pedido.usuario_email` (del JWT, al confirmar), `item_pedido.nombre_producto`, `sku` y `precio_unitario` (de catalog vía Feign, al agregar). Se **congelan** al transaccionar para que el historial no llame a auth ni catalog. El **stock no se replica**: se consulta en vivo |

### `api-gateway` → sin base de datos

Spring Cloud Gateway reactivo (sin `starter-web`). Enruta `/api/v1/**`, valida el JWT, aplica CORS y **no
expone `/api/v1/internal/**`** (desde el 8080 da 404; solo `order-service` alcanza el endpoint interno de
catalog dentro de la red).

### Configuración de carga del SQL

Cada servicio de dominio levanta su esquema con dos propiedades en `application.properties`:

```properties
spring.sql.init.mode=always
spring.jpa.hibernate.ddl-auto=validate
```

> No agregar `spring.jpa.defer-datasource-initialization`: con `validate` haría correr la validación contra una
> base vacía y el servicio no arranca. El `schema.sql` empieza con `DROP TABLE`, así que cada arranque recrea la
> base (reproducible en desarrollo); cambiar `spring.sql.init.mode` a `never` para conservar datos.

## Estructura

| Carpeta | Qué es | Dueño |
| --- | --- | --- |
| `backend/api-gateway/` | Spring Cloud Gateway, punto de entrada y filtro JWT | Dev A |
| `backend/auth-service/` | Registro, login, emisión del JWT | Dev A |
| `backend/catalog-service/` | Ingredientes, recetas, productos, match, métricas | Dev B |
| `backend/order-service/` | Carrito, pedidos, estados, cliente Feign | Dev A |
| `backend/oursour-common/` | `ApiError`, cabeceras y validador JWT. Nada de dominio | En pareja |
| `android/` | App Compose. Pantallas repartidas por dominio | A y B |
| `docs/` | Contrato público, contrato interno, guía de arquitectura | En pareja |

El reparto es por rebanada vertical: **Dev A** toma identidad y pedidos, **Dev B** catálogo y
recomendación, 52 puntos cada uno. Etiquetas `dev-a` / `dev-b` en los Issues.

## Contratos

- [`docs/api-contract.md`](docs/api-contract.md) — entre la app y el backend. Las rutas `/api/v1/...` no cambiaron con los microservicios.
- [`docs/internal-contract.md`](docs/internal-contract.md) — entre `order-service` y `catalog-service`.

Ambos se cambian solo por Pull Request con la etiqueta `contrato-api`.

## Ramas

`main` (entregas) · `develop` (trabajo diario) · `feature/*`, `fix/*`, `docs/*` salen de `develop`.

## Commits

`tipo(alcance): descripción` — tipos: feat, fix, docs, refactor, test, chore.
Alcances: `gateway`, `auth`, `catalog`, `order`, `common`, `android`, `bd`, `match`, `carrito`, `ui`, `docs`.

## Requisitos y cómo levantar

**Ya disponible:** los tres esquemas y sus seeds están en `backend/<servicio>/src/main/resources/`
(`schema.sql` + `data.sql`). Se cargan solos al arrancar cada servicio con `spring.sql.init.mode=always` y
`spring.jpa.hibernate.ddl-auto=validate` (ver sección "Base de datos por microservicio").

Usuarios de prueba del seed (contraseñas BCrypt, datos sintéticos):

| Email | Contraseña | Rol |
| --- | --- | --- |
| `admin@oursour.cl` | `Admin123!` | ROLE_ADMIN |
| `valentina@demo.cl` | `Demo123!` | ROLE_USER |
| `matias@demo.cl` | `Demo123!` | ROLE_USER |

Versiones fijadas: Spring Boot 3.3.5, Spring Cloud 2023.0.3, springdoc 2.6.0, Java 17 (compila también
con JDK 24 gracias a Lombok 1.18.38 y Byte Buddy 1.17.5 fijados en los `pom.xml`).

```bash
cd backend
docker compose up --build
./scripts/smoke-test.sh
```

Si ya tienes un MySQL local en el 3306: `MYSQL_HOST_PORT=3307 docker compose up --build` (los servicios usan
la red interna y no cambian).

`scripts/smoke-test.sh` recorre el checklist de "backend listo" por el gateway con `curl`
(`CATALOGO_APAGADO=1` agrega la prueba del 503 deteniendo catalog).

Swagger por servicio: auth http://localhost:8081/swagger-ui.html · catalog http://localhost:8082/swagger-ui.html ·
order http://localhost:8083/swagger-ui.html

order-service llama al catalog real por defecto; `CATALOG_STUB=true` lo hace usar datos fijos para trabajar
sin catalog levantado.

Orden de arranque previsto: MySQL (3 esquemas + 3 usuarios) → `auth-service` y `catalog-service` →
`order-service` → `api-gateway`. Sin Eureka: el gateway enruta por URL fija.
