# order-service

| | |
| --- | --- |
| Puerto | 8083 |
| Esquema MySQL | `oursour_order`: `pedido`, `item_pedido` |

Carrito en `ABIERTO`, pedidos y transiciones de estado. Usa un cliente Feign (`client/CatalogClient`) para consultar el catalogo. Copia `precio_unitario`, `nombre_producto` y `sku` al agregar un item.
