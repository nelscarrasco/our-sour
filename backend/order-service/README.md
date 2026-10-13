# order-service

| | |
| --- | --- |
| Dueño | Dev A (revisa el otro) |
| Puerto | 8083 |
| Esquema MySQL | `oursour_order`: `pedido`, `item_pedido` (sin FK a usuario ni producto) |

Carrito en `ABIERTO`, pedidos y transiciones de estado. Único servicio con cliente Feign (`client/CatalogClient`). Copia `precio_unitario`, `nombre_producto` y `sku` al agregar un ítem.

CU-09 a CU-13, CU-16.

Proyecto pendiente de generar desde el initializr de Spring, el mismo día que los demás y con las mismas
versiones (ver `docs/arquitectura-microservicios.md`, sección "Estructura del repositorio").
