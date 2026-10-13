# Contrato interno — order-service → catalog-service

> **Estado: BORRADOR para revisión en pareja.** Se cambia solo por Pull Request con la etiqueta
> `contrato-api`. Dueño del lado servidor: Dev B (`catalog-service`). Dueño del lado cliente: Dev A
> (`order-service`, `CatalogClient`).

Es la única llamada entre servicios del sistema. `catalog-service` no llama a nadie y `auth-service`
no llama a nadie: el grafo de dependencias tiene un solo arco y ningún ciclo.

## 1. Endpoint

`GET /api/v1/internal/productos?ids=3,7,12`

| Tema | Regla |
| --- | --- |
| Quién lo llama | Solo `order-service`, por Feign, directo al puerto de `catalog-service` (8082) o por `lb://catalog-service` si usan Eureka |
| Gateway | **No tiene ruta.** `GET /api/v1/internal/**` a través del 8080 responde 404. La app Android nunca lo ve |
| Autenticación | Exige `Authorization: Bearer <token>`: el mismo token del usuario, propagado por un `RequestInterceptor` de Feign |
| Rol | Cualquier usuario autenticado. No exige `ROLE_ADMIN` |
| Lote | `ids` acepta de 1 a 50 IDs. Confirmar un carrito es **una** llamada, nunca una por ítem |
| IDs duplicados | Se ignoran; cada producto aparece una vez |
| IDs inexistentes | No aparecen en la respuesta. No es un error |
| Productos inactivos | **Sí** aparecen, con `activo: false`. `order-service` necesita distinguir "dado de baja" de "no existe" |

## 2. Respuesta 200 — lista de `ProductoSnapshot`

```json
[
  {
    "id": 3,
    "sku": "OS-LIM-250",
    "nombre": "Jugo de limón Our Sour 250 ml",
    "precioUnitario": 3490.00,
    "stockSimulado": 40,
    "activo": true
  }
]
```

Seis campos, ni uno más. Es un DTO pensado para máquinas: si la pantalla de la app necesita un campo
nuevo, va en `ProductoResponse` del contrato público, no aquí.

`order-service` define su **propio** `record ProductoSnapshotResponse` con estos seis campos. No se
comparte por un módulo común: compartir DTO de dominio vuelve a acoplar los dos servicios al compilar.

## 3. Errores

| `catalog-service` responde | `order-service` lo traduce a | Código para la app |
| --- | --- | --- |
| 200 con `activo: false` | 409 | `PRODUCTO_INACTIVO` |
| 200 con `stockSimulado` menor que la cantidad pedida | 409 | `STOCK_INSUFICIENTE` |
| 200 sin el ID pedido | 404 | `NO_ENCONTRADO` |
| 400 (`ids` vacío, más de 50, no numérico) | 500 | `ERROR_INTERNO` — es un defecto de `order-service` |
| 401 (la cabecera no se propagó) | 500 | `ERROR_INTERNO` — nunca se presenta como 401 a la app |
| Sin respuesta o tiempo de espera agotado | 503 | `CATALOGO_NO_DISPONIBLE` |

La traducción vive en `CatalogErrorDecoder`, dentro del paquete `client` de `order-service`.

## 4. Cuándo se llama

| Operación de `order-service` | Qué valida | Qué copia al ítem |
| --- | --- | --- |
| `POST /carrito/items` | Existe, activo, stock suficiente | `precio_unitario`, `nombre_producto`, `sku` |
| `PUT /carrito/items/{itemId}` | Activo, stock para la nueva cantidad | Nada: el precio ya está congelado |
| `POST /carrito/confirmar` | Todos los ítems activos y con stock, en una sola llamada | Nada |

Se **replica** lo que debe quedar congelado (precio, nombre, SKU). Se **consulta en vivo** lo que debe
estar fresco (stock, `activo`). El stock no se descuenta en el MVP, así que no hay transacción
distribuida: `catalog-service` solo se lee.

## 5. Pruebas que lo cubren

- `catalog-service`: prueba de integración del endpoint con IDs válidos, inexistentes, inactivos y un lote de 51.
- `order-service`: prueba unitaria de `CatalogErrorDecoder` por cada fila de la sección 3, sin Spring ni red.
- Script de humo: `GET /api/v1/internal/productos` por el 8080 devuelve 404; por el 8082 sin token devuelve 401.

## 6. Pendiente de verificar contra documentación vigente

Las firmas de `RequestInterceptor` y `ErrorDecoder`, y los nombres de las propiedades de tiempo de
espera de Spring Cloud OpenFeign, dependen de la versión que fije el BOM. No están escritas aquí a
propósito; anótenlas en el `README.md` cuando generen los proyectos.
