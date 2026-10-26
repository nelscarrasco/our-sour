# Contrato de API — Our Sour v1

> **Estado: BORRADOR para revisión en pareja (Issue #1).** Una vez acordado, solo se cambia por
> Pull Request con la etiqueta `contrato-api` y aviso al otro integrante.
> Los puntos marcados con **[DECIDIR]** son propuestas que hay que confirmar entre los dos.
>
> **v1.1 (microservicios):** las rutas no cambian. Cambian el punto de entrada (el gateway), los claims del JWT
> y se agregan dos códigos de error. El contrato entre servicios vive aparte, en `docs/internal-contract.md`.

## 1. Convenciones

| Tema | Regla |
| --- | --- |
| Base | `/api/v1` |
| Punto de entrada | Un solo host: el `api-gateway` en el puerto 8080. La app nunca llama a los puertos de los servicios (8081-8083) |
| Formato | JSON, UTF-8, `Content-Type: application/json` |
| Nombres de campo | `camelCase`, en español, igual que este documento |
| Autenticación | Cabecera `Authorization: Bearer <token>`. Rutas públicas: solo `/auth/registro` y `/auth/login` |
| Fechas | ISO-8601 sin zona: `2026-10-12T15:30:00` |
| Dinero | Número JSON con 2 decimales (`precioUnitario: 3490.00`). Moneda: CLP. La app lo muestra sin decimales. **[DECIDIR]** número vs. string |
| IDs | Número entero. `Long` en `usuario`, `pedido` e `itemPedido`; `Int` en el resto |
| Campos nulos | Se envían como `null`, no se omiten |
| Borrado | Siempre lógico (`activo = false`). `DELETE` responde 204 |
| Total y precios | Los calcula el servidor. El cliente **nunca** envía `total` ni `precioUnitario` |

### 1.1 Paginación

Petición: `?page=0&size=20` (`page` desde 0, `size` máximo 50). Respuesta:

```json
{
  "contenido": [ ],
  "pagina": 0,
  "tamano": 20,
  "totalElementos": 57,
  "totalPaginas": 3
}
```

### 1.2 Error uniforme (`ApiError`)

Toda respuesta 4xx/5xx tiene esta forma, incluidos los 401 y 403 generados por Spring Security.

```json
{
  "timestamp": "2026-10-12T15:30:00",
  "status": 409,
  "codigo": "STOCK_INSUFICIENTE",
  "mensaje": "No hay stock suficiente de Jugo de limón.",
  "errores": [
    { "campo": "cantidad", "mensaje": "debe ser mayor que 0" }
  ]
}
```

`errores` es una lista vacía salvo en errores de validación. `mensaje` es apto para mostrar al usuario.

| `codigo` | HTTP | Cuándo |
| --- | --- | --- |
| `VALIDACION` | 400 | Cuerpo o parámetros inválidos (`errores` trae el detalle por campo) |
| `NO_AUTENTICADO` | 401 | Falta el token, está mal formado o expiró |
| `CREDENCIALES_INVALIDAS` | 401 | Login fallido. Mismo mensaje exista o no el correo |
| `ACCESO_DENEGADO` | 403 | Token válido pero sin el rol, o pedido de otro usuario |
| `NO_ENCONTRADO` | 404 | El recurso no existe o está dado de baja |
| `EMAIL_YA_REGISTRADO` | 409 | Registro con correo existente |
| `STOCK_INSUFICIENTE` | 409 | La cantidad pedida supera `stockSimulado` |
| `PEDIDO_NO_EDITABLE` | 409 | Modificar ítems de un pedido que no está `ABIERTO` |
| `CARRITO_VACIO` | 409 | Confirmar un carrito sin ítems |
| `TRANSICION_INVALIDA` | 409 | Cambio de estado no permitido (incluye cancelar fuera de `SOLICITADO`) |
| `NOMBRE_DUPLICADO` | 409 | Ingrediente, receta o SKU repetido |
| `ERROR_INTERNO` | 500 | Cualquier otra cosa. Nunca con stack trace |

| `PRODUCTO_INACTIVO` | 409 | Agregar o confirmar un producto dado de baja en el catálogo |
| `CATALOGO_NO_DISPONIBLE` | 503 | `order-service` no obtuvo respuesta de `catalog-service` a tiempo |
| `SERVICIO_NO_DISPONIBLE` | 503 | El gateway no pudo conectarse con el servicio de destino (detenido o sin responder). La app puede reintentar |

**Regla 401 / 403:** sin token o token inválido → 401, lo emite el **gateway**. Token válido sin permiso → 403, lo emite el **servicio de destino**.

`ERROR_INTERNO` también cubre el caso en que `catalog-service` responde 401 a una llamada interna: es un defecto de propagación de la cabecera, nunca se presenta al usuario como 401.

### 1.3 Token JWT

Lo emite solo `auth-service`. Lo validan el gateway y cada servicio por su cuenta, con la misma clave (variable de entorno, nunca en el repositorio).

| Claim | Tipo | Uso |
| --- | --- | --- |
| `sub` | string | El email, por compatibilidad con Spring Security |
| `uid` | número | `id` del usuario. `order-service` lo escribe en `pedido.usuario_id` sin consultar a `auth-service` |
| `email` | string | Se copia en `pedido.usuario_email` al crear el carrito |
| `roles` | lista de string | `ROLE_USER`, `ROLE_ADMIN` |
| `exp` | número | 24 horas en desarrollo |

La app no lee los claims: guarda el token como texto opaco en DataStore y usa `roles` de `AuthResponse`.

## 2. Enumeraciones

| Enum | Valores |
| --- | --- |
| `CategoriaIngrediente` | `DESTILADO`, `FRUTA`, `JUGO`, `LICOR`, `OTRO` |
| `EstadoPedido` | `ABIERTO`, `SOLICITADO`, `EN_PREPARACION`, `COMPLETADO`, `CANCELADO` |
| `UnidadMedida` | `ML`, `OZ`, `GR`, `UNIDAD`, `CUCHARADA`, `CUCHARADITA`, `HOJA`, `GOTA`, `AL_GUSTO` |
| Roles (texto) | `ROLE_USER`, `ROLE_ADMIN` |

Transiciones permitidas de `EstadoPedido`:

| Desde | Hacia | Quién |
| --- | --- | --- |
| `ABIERTO` | `SOLICITADO` | Consumidor (`/carrito/confirmar`) |
| `SOLICITADO` | `EN_PREPARACION` | Admin |
| `SOLICITADO` | `CANCELADO` | Consumidor (dueño) o Admin |
| `EN_PREPARACION` | `COMPLETADO` | Admin |
| `COMPLETADO`, `CANCELADO` | — | Finales para el consumidor |

Corrección de errores, **solo Admin** (mismo `PATCH /admin/pedidos/{id}/estado`): puede devolver un pedido
exactamente un paso atrás. Es seguro porque el stock no se descuenta al comprar.

| Desde | Hacia |
| --- | --- |
| `EN_PREPARACION` | `SOLICITADO` |
| `COMPLETADO` | `EN_PREPARACION` |
| `CANCELADO` | `SOLICITADO` |

## 3. Objetos compartidos

```jsonc
// IngredienteResponse  (generico = esta en casi todas las recetas, como el hielo)
{ "id": 12, "nombre": "Pisco", "categoria": "DESTILADO", "activo": true, "generico": false }

// ProductoResponse
{
  "id": 3, "sku": "OS-LIM-250", "nombre": "Jugo de limón Our Sour 250 ml",
  "descripcion": "…", "precioUnitario": 3490.00, "stockSimulado": 40,
  "ingredienteId": 7,            // null si el producto no cubre un ingrediente
  "activo": true
}

// RecetaResumenResponse
{
  "id": 5, "titulo": "Pisco Sour", "descripcion": "…",
  "conAlcohol": true, "imagenUrl": null
}

// PedidoResponse (el carrito es un pedido en ABIERTO)
{
  "id": 88, "estado": "ABIERTO", "total": 6980.00,
  "creadoEn": "2026-10-12T15:30:00", "actualizadoEn": "2026-10-12T15:31:10",
  "items": [
    {
      "id": 301, "productoId": 3, "nombreProducto": "Jugo de limón Our Sour 250 ml",
      "cantidad": 2, "precioUnitario": 3490.00, "subtotal": 6980.00
    }
  ]
}

// PedidoResumenResponse
{
  "id": 88, "estado": "SOLICITADO", "total": 6980.00,
  "cantidadItems": 2, "creadoEn": "2026-10-12T15:30:00",
  "usuarioEmail": null           // solo se completa en /admin/pedidos
}
```

## 4. Endpoints

### 4.1 Autenticación

#### `POST /auth/registro` — público · CU-01
Petición:
```json
{ "email": "ana@correo.cl", "password": "Secreta123", "nombre": "Ana" }
```
Validación: `email` formato válido, máx 120; `password` mín 8, máx 72; `nombre` 1–80.
Respuesta **201** `AuthResponse`:
```json
{
  "token": "eyJ…", "email": "ana@correo.cl", "nombre": "Ana",
  "roles": ["ROLE_USER"]
}
```
Errores: 400 `VALIDACION`, 409 `EMAIL_YA_REGISTRADO`. El registro siempre crea `ROLE_USER`.

#### `POST /auth/login` — público · CU-02
Petición: `{ "email": "…", "password": "…" }` → **200** `AuthResponse`.
Errores: 400 `VALIDACION`, 401 `CREDENCIALES_INVALIDAS`.

#### `GET /auth/me` — autenticado
→ **200** `{ "id": 1, "email": "…", "nombre": "…", "roles": ["ROLE_USER"] }`
Errores: 401.

### 4.2 Ingredientes

#### `GET /ingredientes` — autenticado · CU-04
Query opcional: `categoria` (enum), `q` (fragmento de nombre). Sin paginación: el catálogo se cachea completo en Room.
→ **200** `IngredienteResponse[]` (solo `activo = true`, ordenados por nombre).

#### `POST /ingredientes` — ADMIN
Petición: `{ "nombre": "Maracuyá", "categoria": "FRUTA" }` → **201** `IngredienteResponse`.
Errores: 400, 401, 403, 409 `NOMBRE_DUPLICADO`.

#### `PUT /ingredientes/{id}` — ADMIN
Misma petición → **200** `IngredienteResponse`. Errores: 400, 401, 403, 404.

#### `DELETE /ingredientes/{id}` — ADMIN
→ **204** (baja lógica). Errores: 401, 403, 404.

### 4.3 Recetas

#### `POST /recetas/match` — autenticado · CU-06, CU-07, CU-18, CU-19
Petición:
```json
{
  "ingredienteIds": [12, 7, 33],
  "incluirCasiPreparables": true,
  "maxFaltantes": 2
}
```
- `ingredienteIds` puede ser vacío (ver despensa vacía).
- `maxFaltantes`: opcional, por defecto 2, el servidor lo limita a 3.
- Los duplicados se ignoran.

Respuesta **200** `MatchResponse`:
```json
{
  "preparables": [
    {
      "receta": { "id": 5, "titulo": "Pisco Sour", "descripcion": "…", "conAlcohol": true, "imagenUrl": null },
      "cobertura": 1.0,
      "faltantes": []
    }
  ],
  "casiPreparables": [
    {
      "receta": { "id": 9, "titulo": "Limonada de menta", "descripcion": "…", "conAlcohol": false, "imagenUrl": null },
      "cobertura": 0.67,
      "faltantes": [
        {
          "ingredienteId": 7, "nombre": "Jugo de limón",
          "producto": { "id": 3, "sku": "OS-LIM-250", "nombre": "…", "descripcion": "…",
                        "precioUnitario": 3490.00, "stockSimulado": 40, "ingredienteId": 7, "activo": true }
        },
        { "ingredienteId": 21, "nombre": "Hielo", "producto": null }
      ]
    }
  ],
  "otrasConTusIngredientes": [
    {
      "receta": { "id": 2, "titulo": "Mojito Tradicional", "descripcion": "…", "conAlcohol": true, "imagenUrl": null },
      "cobertura": 0.33,
      "faltantes": [ { "ingredienteId": 14, "nombre": "Jugo de lima", "producto": { "…": "ProductoResponse" } } ]
    }
  ],
  "ingredientesIgnorados": [999],
  "sugerenciasDeInicio": false
}
```
Reglas:
- `faltantes[].producto` es `null` para ingredientes genéricos: la app solo informa, sin botón (CU-07).
- Orden: `preparables` por `cobertura` descendente y luego `titulo`; `casiPreparables` igual, después.
- `cobertura` = obligatorios cubiertos / obligatorios totales, entre 0 y 1.
- Si `incluirCasiPreparables` es `false`, `casiPreparables` y `otrasConTusIngredientes` son `[]`.
- `otrasConTusIngredientes`: recetas que usan al menos uno de tus ingredientes pero a las que les faltan más
  de `maxFaltantes`. Orden: menos faltantes primero, luego `titulo`. Máximo 10.
- **Ingredientes genéricos** (`generico = true`, en el seed solo el Hielo): están en casi todas las recetas, así
  que compartirlos no basta para que una receta coincida. Una receta aparece solo si comparte al menos un
  ingrediente no genérico con la despensa. Si el usuario no tiene el genérico, igual aparece como faltante.
- Despensa vacía, o solo con genéricos: `preparables` trae las recetas con menos obligatorios y
  `sugerenciasDeInicio = true`.
- IDs inexistentes: no fallan, vuelven en `ingredientesIgnorados` (CU-18).
- Cada llamada registra la consulta sin datos personales (CU-19).

Errores: 400 si `ingredienteIds` falta o `maxFaltantes` < 0, 401.

#### `GET /recetas` — autenticado
Query: `page`, `size`, `conAlcohol` (opcional, boolean). → **200** página de `RecetaResumenResponse`.

#### `GET /recetas/{id}` — autenticado · CU-08
→ **200** `RecetaDetalleResponse`:
```json
{
  "id": 5, "titulo": "Pisco Sour", "descripcion": "…",
  "preparacion": "1. Agitar con hielo…\n2. Colar…",
  "conAlcohol": true, "imagenUrl": null,
  "productoDestacado": null,
  "ingredientes": [
    {
      "ingredienteId": 12, "nombre": "Pisco", "categoria": "DESTILADO",
      "cantidad": 60.00, "unidad": "ML", "opcional": false,
      "producto": null
    },
    {
      "ingredienteId": 7, "nombre": "Jugo de limón", "categoria": "JUGO",
      "cantidad": 30.00, "unidad": "ML", "opcional": false,
      "producto": { "id": 3, "sku": "OS-LIM-250", "…": "ProductoResponse" }
    }
  ]
}
```
- `productoDestacado`: producto Our Sour que protagoniza la receta (`receta.producto_id`), o `null`.
- `ingredientes[].producto`: producto que cubre ese ingrediente (`producto.ingrediente_id`), o `null`. La app decide qué es "faltante" cruzando con su despensa en Room. **[DECIDIR]**
- Errores: 401, 404.

#### `POST /recetas` — ADMIN · CU-15
```json
{
  "titulo": "Pisco Sour", "descripcion": "…", "preparacion": "…",
  "conAlcohol": true, "imagenUrl": null, "productoId": null,
  "ingredientes": [
    { "ingredienteId": 12, "cantidad": 60, "unidad": "ML", "opcional": false }
  ]
}
```
Validación: `titulo` 1–120, `descripcion` ≤ 500, `cantidad` > 0, **al menos un ingrediente con `opcional = false`**, sin ingredientes repetidos.
→ **201** `RecetaDetalleResponse`. Errores: 400, 401, 403, 409 `NOMBRE_DUPLICADO`.

#### `PUT /recetas/{id}` — ADMIN
Misma petición. **Reemplaza** la lista completa de ingredientes. → **200**. Errores: 400, 401, 403, 404.

#### `DELETE /recetas/{id}` — ADMIN
→ **204**. Errores: 401, 403, 404.

### 4.4 Productos

#### `GET /productos` — autenticado
Query: `page`, `size`, `q`. → **200** página de `ProductoResponse` (solo activos).

#### `GET /productos/{id}` — autenticado
→ **200** `ProductoResponse`. Errores: 401, 404.

#### `GET /productos/por-ingrediente` — autenticado
Query: `ids` repetido (`?ids=7&ids=21`). → **200** `ProductoResponse[]`. Error 400 si no hay `ids`.

#### `POST /productos` — ADMIN · CU-14
```json
{
  "sku": "OS-LIM-250", "nombre": "…", "descripcion": "…",
  "precioUnitario": 3490.00, "stockSimulado": 40, "ingredienteId": 7
}
```
Validación: `precioUnitario` ≥ 0, `stockSimulado` ≥ 0, `ingredienteId` opcional (puede ser `null`).
→ **201** `ProductoResponse`. Errores: 400, 401, 403, 409 `NOMBRE_DUPLICADO` (SKU).

#### `PUT /productos/{id}` — ADMIN → **200**. Errores: 400, 401, 403, 404, 409.
#### `DELETE /productos/{id}` — ADMIN → **204**. Errores: 401, 403, 404.

### 4.5 Carrito

Todos devuelven el `PedidoResponse` completo del carrito. El carrito es el pedido del usuario en `ABIERTO`; se crea vacío si no existe.

| Endpoint | Petición | Respuesta | Errores |
| --- | --- | --- | --- |
| `GET /carrito` | — | 200 `PedidoResponse` | 401 |
| `POST /carrito/items` | `{ "productoId": 3, "cantidad": 2 }` | 200 `PedidoResponse` | 400, 401, 404, 409 `STOCK_INSUFICIENTE` / `PRODUCTO_INACTIVO`, 503 |
| `PUT /carrito/items/{itemId}` | `{ "cantidad": 3 }` | 200 `PedidoResponse` | 400, 401, 404, 409, 503 |
| `DELETE /carrito/items/{itemId}` | — | 200 `PedidoResponse` | 401, 404 |
| `POST /carrito/confirmar` | — | 200 `PedidoResponse` en `SOLICITADO` | 401, 409 `CARRITO_VACIO` / `STOCK_INSUFICIENTE` / `PRODUCTO_INACTIVO`, 503 |

Reglas:
- Agregar un producto que ya está en el carrito **suma** cantidad, no crea otro ítem.
- `cantidad` entre 1 y 99. `PUT` con `cantidad` 0 es 400; para quitar se usa `DELETE`.
- `precioUnitario`, `nombreProducto` y `sku` del ítem se copian del catálogo al agregar y no cambian después.
- 503 `CATALOGO_NO_DISPONIBLE` significa que el carrito no cambió: la app puede reintentar.
- Si el ítem existe pero es de otro usuario: 404 (no se revela su existencia).
- Tras `confirmar`, `GET /carrito` devuelve un carrito nuevo vacío.
- El stock **no** se descuenta.

### 4.6 Pedidos (consumidor)

| Endpoint | Query / petición | Respuesta | Errores |
| --- | --- | --- | --- |
| `GET /pedidos` | `page`, `size` | 200 página de `PedidoResumenResponse` (sin el carrito `ABIERTO`, más nuevo primero) | 401 |
| `GET /pedidos/{id}` | — | 200 `PedidoResponse` | 401, 403, 404 |
| `POST /pedidos/{id}/cancelar` | — | 200 `PedidoResponse` en `CANCELADO` | 401, 403, 404, 409 `TRANSICION_INVALIDA` |

### 4.7 Administración

#### `GET /admin/pedidos` — ADMIN
Query: `estado` (opcional), `page`, `size`. → **200** página de `PedidoResumenResponse` con `usuarioEmail` completo. No incluye pedidos `ABIERTO`.

#### `PATCH /admin/pedidos/{id}/estado` — ADMIN · CU-16
Petición: `{ "nuevoEstado": "EN_PREPARACION" }` → **200** `PedidoResponse`.
Errores: 400, 401, 403, 404, 409 `TRANSICION_INVALIDA`.

#### `GET /admin/metricas/ingredientes-top` — ADMIN · CU-17
Query, todos opcionales: `desde`, `hasta` (fechas `yyyy-MM-dd`, ambas incluidas) y `limite` (por defecto 10, máximo 50).
Sin `hasta` se usa hoy; sin `desde`, 30 días antes de `hasta`. Es decir, sin fechas: los últimos 30 días.
Cuenta cuántas veces apareció cada ingrediente en una búsqueda de `POST /recetas/match` (tabla `consulta_ingrediente`).
→ **200**
```json
[ { "ingredienteId": 12, "nombre": "Pisco", "veces": 48 } ]
```

#### `GET /admin/metricas/recetas-top` — ADMIN · CU-17
Mismos parámetros. Cuenta cuántas veces se abrió el detalle de cada receta: cada `GET /recetas/{id}` registra
una visita en la tabla `visita_receta`. Aparecer en un resultado de match **no** cuenta. → **200**
```json
[ { "recetaId": 5, "titulo": "Pisco Sour", "veces": 31 } ]
```
Errores de ambos: 400 (`desde` > `hasta`, formato de fecha o `limite` < 1), 401, 403.

## 5. Decisiones abiertas

- [ ] **Dinero como número o string.** Número es más simple en Retrofit/Moshi; string evita problemas de redondeo con `BigDecimal`.
- [x] **`UnidadMedida`.** Decidido: la lista que usan el esquema (`ck_ri_unidad`), el seed y `catalog-service`: `ML`, `OZ`, `GR`, `UNIDAD`, `CUCHARADA`, `CUCHARADITA`, `HOJA`, `GOTA`, `AL_GUSTO`. Las rodajas se expresan como `UNIDAD`.
- [x] **`sugerenciasDeInicio`** en `MatchResponse` para la despensa vacía. Implementado.
- [ ] **`producto` dentro de cada ingrediente del detalle**, en vez de que la app llame a `/productos/por-ingrediente`.
- [x] **"Receta más consultada" (`recetas-top`).** Decidido: cuenta las aperturas del detalle (`GET /recetas/{id}`), registradas en la tabla `visita_receta` del esquema `oursour_catalog`. Aparecer en un match no cuenta. Implementado en #70.
- [x] **Rango por defecto de las métricas.** Decidido: `desde`, `hasta` y `limite` son opcionales; sin fechas se toman los últimos 30 días. Implementado en #70.
- [ ] **Método del match:** `POST /recetas/match` (propuesto) o `GET /recetas?ingredientes=1,2,3`.
- [ ] **Paginación** en `GET /ingredientes`: propuesto sin paginar por el caché de Room.

## 6. Cómo se cambia este documento

1. Rama `docs/contrato-<tema>` desde `develop`.
2. PR con la etiqueta `contrato-api`, revisado por el otro integrante.
3. El que cambia avisa antes de mezclar. Cada dueño de rebanada actualiza sus DTO, controladores y dobles del lado que le toca.
4. Si el cambio afecta a `ProductoSnapshot`, también se actualiza `docs/internal-contract.md` en el mismo PR.
