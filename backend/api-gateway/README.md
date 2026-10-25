# api-gateway

| | |
| --- | --- |
| Puerto | 8080 |
| Esquema MySQL | ninguno |

Punto de entrada unico. Enruta `/api/v1/**` por prefijo, valida firma y expiracion del JWT y responde 401 con `ApiError`. Aplicacion reactiva con Spring Cloud Gateway sobre WebFlux. No expone `/api/v1/internal/**`.
