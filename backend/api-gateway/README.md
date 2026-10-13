# api-gateway

| | |
| --- | --- |
| Dueño | Dev A (revisa el otro) |
| Puerto | 8080 |
| Esquema MySQL | ninguno |

Punto de entrada único. Enruta `/api/v1/**` por prefijo, valida firma y expiración del JWT y responde 401 con `ApiError`. Aplicación reactiva (Spring Cloud Gateway sobre WebFlux): **no** agregar `spring-boot-starter-web` ni JPA. Sin ruta para `/api/v1/internal/**`.

Las rutas las escriben los dos dueños: toda tarjeta que toque el archivo de rutas lleva `contrato-api`.

Proyecto pendiente de generar desde el initializr de Spring, el mismo día que los demás y con las mismas
versiones (ver `docs/arquitectura-microservicios.md`, sección "Estructura del repositorio").
