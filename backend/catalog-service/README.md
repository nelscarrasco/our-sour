# catalog-service

| | |
| --- | --- |
| Dueño | Dev B (revisa el otro) |
| Puerto | 8082 |
| Esquema MySQL | `oursour_catalog`: `ingrediente`, `receta`, `receta_ingrediente`, `producto`, `consulta_ingrediente` |

Ingredientes, recetas, productos, `RecetaMatchService`, métricas y el endpoint interno `GET /api/v1/internal/productos` (ver `docs/internal-contract.md`). No llama a ningún otro servicio.

CU-04, CU-06, CU-07, CU-08, CU-14, CU-15, CU-17, CU-18, CU-19.

Proyecto pendiente de generar desde el initializr de Spring, el mismo día que los demás y con las mismas
versiones (ver `docs/arquitectura-microservicios.md`, sección "Estructura del repositorio").
