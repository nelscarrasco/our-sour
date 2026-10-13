# auth-service

| | |
| --- | --- |
| Dueño | Dev A (revisa el otro) |
| Puerto | 8081 |
| Esquema MySQL | `oursour_auth`: `rol`, `usuario`, `usuario_rol` |

Registro, login y emisión del JWT con los claims `uid`, `email` y `roles`. Es el único servicio que **firma** tokens.

CU-01, CU-02, CU-03.

Proyecto pendiente de generar desde el initializr de Spring, el mismo día que los demás y con las mismas
versiones (ver `docs/arquitectura-microservicios.md`, sección "Estructura del repositorio").
