# catalog-service

| | |
| --- | --- |
| Dueño | Dev B (revisa el otro) |
| Puerto | 8082 |
| Esquema MySQL | `oursour_catalog`: `ingrediente`, `producto`, `receta`, `receta_ingrediente`, `consulta`, `consulta_ingrediente`, `visita_receta` |
| Swagger | http://localhost:8082/swagger-ui.html |

Ingredientes, recetas, productos, `RecetaMatchService`, métricas y el endpoint interno `GET /api/v1/internal/productos` (ver `docs/internal-contract.md`). No llama a ningún otro servicio.

CU-04, CU-06, CU-07, CU-08, CU-14, CU-15, CU-17, CU-18, CU-19.

## Endpoints

| Ruta | Rol |
| --- | --- |
| `GET /api/v1/ingredientes` (`categoria`, `q`) | autenticado |
| `POST`, `PUT /{id}`, `DELETE /{id}` sobre `/api/v1/ingredientes` | ADMIN |
| `GET /api/v1/productos` (paginado, `q`), `GET /{id}`, `GET /por-ingrediente?ids=` | autenticado |
| `POST`, `PUT /{id}`, `DELETE /{id}` sobre `/api/v1/productos` | ADMIN |
| `POST /api/v1/recetas/match` | autenticado |
| `GET /api/v1/recetas` (paginado, `conAlcohol`), `GET /{id}` | autenticado |
| `POST`, `PUT /{id}`, `DELETE /{id}` sobre `/api/v1/recetas` | ADMIN |
| `GET /api/v1/admin/metricas/ingredientes-top`, `/recetas-top` (`desde`, `hasta`, `limite`) | ADMIN |
| `GET /api/v1/internal/productos?ids=` (1 a 50) | autenticado, solo por Feign; el gateway responde 404 |

El servicio revalida el JWT con la misma clave que auth: llamado directo al 8082 sin token responde 401.
Todas las bajas son lógicas (`activo = false`).

## Match

1. Se descartan duplicados; los IDs inexistentes o inactivos vuelven en `ingredientesIgnorados`.
2. Una consulta trae las recetas activas que usan como **obligatorio** algún ingrediente de la despensa
   (usa el índice `ix_ri_ingrediente`); otra trae todos los ingredientes de esas candidatas.
3. Preparable: la despensa cubre todos los obligatorios. Casi preparable: faltan entre 1 y `maxFaltantes`
   (por defecto 2, tope 3). Si faltan más, la receta va en `otrasConTusIngredientes` (máximo 10, menos
   faltantes primero). Los opcionales nunca cuentan.
   - Los ingredientes con `generico = true` (en el seed, solo el Hielo) están en casi todas las recetas: compartirlos
     no basta para que una receta coincida. Si el usuario no los tiene, igual aparecen como faltantes.
4. `cobertura` = obligatorios cubiertos / obligatorios, redondeada a 2 decimales. Orden: cobertura
   descendente y luego título.
5. Cada faltante trae el primer producto activo que cubre ese ingrediente, o `null` si es genérico.
6. Despensa vacía (o solo con genéricos): `sugerenciasDeInicio = true` y `preparables` trae las 5 recetas con menos obligatorios.
7. Cada llamada guarda una fila en `consulta` (con el `uid` del JWT) y sus ingredientes válidos en
   `consulta_ingrediente` (CU-19).

## Métricas

- `ingredientes-top` cuenta apariciones en `consulta_ingrediente` (búsquedas de match).
- `recetas-top` cuenta filas de `visita_receta`: cada `GET /recetas/{id}` registra una visita. Esto cierra la
  decisión abierta del contrato ("qué cuenta como consulta de receta") a favor de abrir el detalle.
- Sin fechas, toman los últimos 30 días. `limite` por defecto 10, tope 50.

## Pruebas

```bash
./mvnw test
```

`RecetaMatchServiceTest` (algoritmo de match), `ProductoServiceTest` (lote del endpoint interno) y
`SeguridadCatalogoTest` (401/403 por rol, sin base de datos).

`CatalogIntegracionTest` levanta un MySQL 8 con Testcontainers, carga el `schema.sql` y el `data.sql` reales y
prueba el endpoint interno, el match, las visitas, el mantenedor de recetas y las bajas lógicas. Necesita Docker
corriendo; sin Docker la clase se salta sola.
