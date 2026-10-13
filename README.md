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

_Pendiente: versiones fijadas de Spring Boot y del BOM de Spring Cloud (generadas el mismo día desde el
initializr), `docker-compose` con MySQL y los tres esquemas, orden de arranque de los procesos, usuarios
de prueba y las tres direcciones de Swagger (8081, 8082, 8083)._

Orden de arranque previsto: MySQL → `eureka-server` (si se confirma) → los tres servicios → gateway.
